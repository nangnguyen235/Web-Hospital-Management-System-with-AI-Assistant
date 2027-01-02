"""Suy luận LLM cho ai-model: render prompt bằng chat template nằm trong GGUF (đúng định dạng lúc train),
sinh bằng llama.cpp trên CPU, tách lời gọi công cụ <tool_call>{json}</tool_call> theo định dạng Qwen2.5.

Không giữ trạng thái hội thoại — backend (module trolyai) gửi đủ messages mỗi lần.
"""
from __future__ import annotations

import json
import os
import re
import threading
import time
import uuid
from dataclasses import dataclass, field
from datetime import datetime
from typing import Any, Protocol

from jinja2.exceptions import TemplateError
from jinja2.sandbox import ImmutableSandboxedEnvironment

DUNG = ["<|im_end|>", "<|endoftext|>"]
_MAU_GOI_CONG_CU = re.compile(r"<tool_call>\s*(.*?)\s*</tool_call>", re.DOTALL)
# Cho phép đợi hai lượt ngắn khi có 3 yêu cầu. Vẫn tôn trọng hạn chung từ Java.
_GIAY_CHO_KHOA = float(os.getenv("HIS_AI_GIAY_CHO_KHOA", "10"))
_NGAN_SACH_PROMPT = 1700


def _tojson(x, ensure_ascii=False, indent=None, separators=None, sort_keys=False):
    # Giống transformers (apply_chat_template): KHÔNG escape HTML, giữ nguyên chữ Việt.
    return json.dumps(x, ensure_ascii=ensure_ascii, indent=indent, separators=separators, sort_keys=sort_keys)


def _loi(thong_bao):
    raise TemplateError(thong_bao)


def tao_moi_truong() -> ImmutableSandboxedEnvironment:
    """Môi trường jinja2 cấu hình như transformers để prompt lúc chạy giống từng ký tự prompt lúc train."""
    mt = ImmutableSandboxedEnvironment(trim_blocks=True, lstrip_blocks=True)
    mt.filters["tojson"] = _tojson
    mt.globals["raise_exception"] = _loi
    mt.globals["strftime_now"] = lambda f: datetime.now().strftime(f)
    return mt


def chuan_hoa_tin_nhan(messages: list[dict]) -> list[dict]:
    """OpenAI gửi arguments dạng chuỗi JSON; template Qwen cần dict (nếu không sẽ bị mã hóa JSON hai lần)."""
    kq = []
    for m in messages:
        m = dict(m)
        if m.get("tool_calls"):
            ds = []
            for tc in m["tool_calls"]:
                fn = dict(tc.get("function", tc))
                if isinstance(fn.get("arguments"), str):
                    try:
                        fn["arguments"] = json.loads(fn["arguments"] or "{}")
                    except json.JSONDecodeError:
                        fn["arguments"] = {}
                ds.append({"type": "function", "function": fn})
            m["tool_calls"] = ds
        if m.get("content") is None:
            m["content"] = ""
        kq.append(m)
    return kq


def tach_cong_cu(van_ban: str) -> tuple[str, list[dict]]:
    """Tách các khối <tool_call>; khối hỏng JSON bị bỏ (backend coi như không gọi công cụ)."""
    goi = []
    for khoi in _MAU_GOI_CONG_CU.findall(van_ban):
        try:
            obj = json.loads(khoi)
        except json.JSONDecodeError:
            continue
        if not isinstance(obj, dict) or not isinstance(obj.get("name"), str):
            continue
        tham_so = obj.get("arguments", {})
        if isinstance(tham_so, str):
            try:
                tham_so = json.loads(tham_so)
            except json.JSONDecodeError:
                tham_so = {}
        goi.append({
            "id": "call_" + uuid.uuid4().hex[:12],
            "type": "function",
            "function": {"name": obj["name"], "arguments": json.dumps(tham_so, ensure_ascii=False)},
        })
    noi_dung = _MAU_GOI_CONG_CU.sub("", van_ban).strip()
    return noi_dung, goi


class HetGio(Exception):
    """Quá hạn chót backend gửi (backend đã bỏ request) — không sinh tiếp cho một request không còn ai chờ."""


class BoSinh(Protocol):
    """Phần chạy mô hình — thay bằng bản giả trong test."""

    def dem_token(self, prompt: str) -> int: ...

    def sinh(self, prompt: str, max_tokens: int, temperature: float,
             het_han: float | None = None) -> tuple[str, int]: ...


@dataclass
class KetQuaChat:
    noi_dung: str
    goi_cong_cu: list[dict]
    token_prompt: int
    token_sinh: int
    ly_do_dung: str = field(default="stop")
    giay_cho: float = 0.0
    giay_chuan_bi: float = 0.0
    giay_suy_luan: float = 0.0


class MoHinhChat:
    def __init__(self, bo_sinh: BoSinh, chat_template: str):
        self._bo_sinh = bo_sinh
        self._mau = tao_moi_truong().from_string(chat_template)
        self._khoa = threading.Lock()  # 2 vCPU: mỗi lúc chỉ sinh một câu

    def render(self, messages: list[dict], tools: list[dict] | None) -> str:
        return self._mau.render(messages=chuan_hoa_tin_nhan(messages), tools=tools or None,
                                add_generation_prompt=True)

    def _prompt(self, messages: list[dict], tools: list[dict] | None) -> tuple[str, int]:
        # Giữ system và nguyên lượt đang xử lý, kể cả kết quả công cụ của lượt đó.
        # Khi prompt dài, bỏ trọn các lượt hội thoại cũ nhất.
        dau = next((i for i, tin in enumerate(messages) if tin["role"] == "user"), len(messages))
        cac_luot = [i for i in range(dau, len(messages)) if messages[i]["role"] == "user"]
        prompt = self.render(messages, tools)
        so_token = self._bo_sinh.dem_token(prompt)
        for moc in cac_luot[1:]:
            if so_token <= _NGAN_SACH_PROMPT:
                break
            prompt = self.render(messages[:dau] + messages[moc:], tools)
            so_token = self._bo_sinh.dem_token(prompt)
        return prompt, so_token

    def chat(self, messages: list[dict], tools: list[dict] | None, max_tokens: int, temperature: float,
             het_han: float | None = None) -> KetQuaChat:
        """het_han: mốc time.monotonic() mà backend thôi chờ. Quá mốc lúc chờ khóa, trước khi sinh hoặc giữa chừng
        → HetGio, để request bị bỏ không chiếm CPU của tin đến sau (BR-23: mỗi tin ≤ 45 giây)."""
        bat_dau = time.monotonic()
        cho = _GIAY_CHO_KHOA if het_han is None else min(_GIAY_CHO_KHOA, het_han - bat_dau)
        if cho <= 0:
            raise HetGio("đã quá hạn trước khi chờ mô hình")
        if not self._khoa.acquire(timeout=cho):
            raise HetGio("mô hình đang bận")
        try:
            vao_luot = time.monotonic()
            prompt, token_prompt = self._prompt(messages, tools)
            bat_dau_sinh = time.monotonic()
            if het_han is not None and bat_dau_sinh >= het_han:
                raise HetGio("đã quá hạn khi tới lượt")
            van_ban, token_sinh = self._bo_sinh.sinh(prompt, max_tokens, temperature, het_han)
            xong = time.monotonic()
        finally:
            self._khoa.release()
        if het_han is not None and time.monotonic() >= het_han:
            raise HetGio("sinh quá hạn")
        noi_dung, goi = tach_cong_cu(van_ban)
        return KetQuaChat(noi_dung, goi, token_prompt, token_sinh, "tool_calls" if goi else "stop",
                          vao_luot - bat_dau, bat_dau_sinh - vao_luot, xong - bat_dau_sinh)


class BoSinhLlama:
    """llama.cpp qua llama-cpp-python. Tự giữ KV cache của phần đầu prompt trùng lần trước (system + công cụ)."""

    def __init__(self, duong_dan: str, n_ctx: int, n_threads: int):
        from llama_cpp import Llama, ggml_abort_callback, llama_set_abort_callback

        self.llm = Llama(model_path=duong_dan, n_ctx=n_ctx, n_threads=n_threads, n_threads_batch=n_threads,
                         n_batch=512, verbose=False)
        self._het_han: float | None = None
        self._abort_callback = ggml_abort_callback(lambda _: self._qua_han())
        llama_set_abort_callback(self.llm._ctx.ctx, self._abort_callback, None)

    def _qua_han(self) -> bool:
        return self._het_han is not None and time.monotonic() >= self._het_han

    @property
    def chat_template(self) -> str:
        return self.llm.metadata["tokenizer.chat_template"]

    def dem_token(self, prompt: str) -> int:
        return len(self.llm.tokenize(prompt.encode("utf-8"), add_bos=False, special=True))

    def sinh(self, prompt: str, max_tokens: int, temperature: float,
             het_han: float | None = None) -> tuple[str, int]:
        from llama_cpp import StoppingCriteriaList

        self._het_han = het_han
        dung = None if het_han is None else StoppingCriteriaList([lambda _ids, _logits: self._qua_han()])
        try:
            kq: dict[str, Any] = self.llm.create_completion(prompt, max_tokens=max_tokens, temperature=temperature,
                                                           top_p=0.9, repeat_penalty=1.05, stop=DUNG,
                                                           stopping_criteria=dung)
        except RuntimeError as loi:
            if not self._qua_han():
                raise
            # Decode có thể bị ngắt giữa batch. Lượt sau phải bắt đầu với KV hợp lệ.
            self.llm.reset()
            raise HetGio("đã ngắt suy luận sau khi quá hạn") from loi
        finally:
            self._het_han = None
        return kq["choices"][0]["text"], kq["usage"]["completion_tokens"]
