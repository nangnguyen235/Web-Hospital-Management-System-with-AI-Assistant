"""ai-model — dịch vụ suy luận của trợ lý TheHos (container thứ 4).

Chỉ suy luận, không giữ trạng thái, không có quyền vào CSDL hay Internet (mạng Docker `ai-net` internal):
- POST /v1/chat/completions: tập con chuẩn OpenAI (messages, tools → tool_calls) — backend chạy vòng agent;
- POST /v1/tim-kiem: RAG (FAISS) theo phạm vi do backend quyết định từ JWT;
- GET  /health.
"""
from __future__ import annotations

import json
import logging
import os
import time
import uuid
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from kien_thuc import PHAM_VI, KhoKienThuc, NhungE5, doc_thu_muc
from mo_hinh import BoSinhLlama, HetGio, MoHinhChat

log = logging.getLogger("ai-model")
logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")

CAU_HINH = {
    "mo_hinh": os.getenv("HIS_AI_MO_HINH", "/mo-hinh/thehos-agent.gguf"),
    "embedding": os.getenv("HIS_AI_EMBEDDING", "/mo-hinh/e5-small"),
    "kien_thuc": os.getenv("HIS_AI_KIEN_THUC", "/kien-thuc"),
    "prompt": os.getenv("HIS_AI_PROMPT", "/tro-ly-ai"),
    "n_ctx": int(os.getenv("HIS_AI_N_CTX", "4096")),
    "luong": int(os.getenv("HIS_AI_LUONG", "2")),
}
TRANG_THAI: dict = {}


class TinNhan(BaseModel):
    role: str
    content: str | None = None
    tool_calls: list[dict] | None = None
    tool_call_id: str | None = None
    name: str | None = None


class YeuCauChat(BaseModel):
    model: str | None = None
    messages: list[TinNhan] = Field(min_length=1)
    tools: list[dict] | None = None
    max_tokens: int = Field(default=256, ge=1, le=1024)
    temperature: float = Field(default=0.3, ge=0.0, le=1.5)
    # Số giây backend còn chờ (phần còn lại của 45 giây) — quá thì bỏ, không sinh cho request không còn ai chờ
    thoi_gian_toi_da_s: float | None = Field(default=None, gt=0, le=600)


class YeuCauTimKiem(BaseModel):
    cau_hoi: str = Field(min_length=1, max_length=2000)
    pham_vi: list[str] = Field(min_length=1)
    k: int = Field(default=3, ge=1, le=10)


def lam_nong(chat: MoHinhChat, thu_muc: Path) -> None:
    """Nạp tiền tố cố định vào KV cache trước khi nhận tin đầu. Không gửi dữ liệu bệnh nhân."""
    mau, tools = thu_muc / "agent-he-thong.txt", thu_muc / "cong-cu.json"
    if not (mau.is_file() and tools.is_file()):
        log.warning("Thiếu tài nguyên prompt, bỏ qua làm nóng")
        return
    try:
        he_thong = mau.read_text(encoding="utf-8").strip()
        cong_cu = json.loads(tools.read_text(encoding="utf-8"))
        kq = chat.chat([{"role": "system", "content": he_thong}], cong_cu, 1, 0.0, time.monotonic() + 90)
        log.info("Đã làm nóng %d token trong %.1f s", kq.token_prompt, kq.giay_suy_luan)
    except (OSError, ValueError, HetGio, RuntimeError) as loi:
        log.warning("Bỏ qua làm nóng (%s)", type(loi).__name__)


def khoi_tao(trang_thai: dict, cau_hinh: dict) -> None:
    t0 = time.perf_counter()
    bo_sinh = BoSinhLlama(cau_hinh["mo_hinh"], cau_hinh["n_ctx"], cau_hinh["luong"])
    trang_thai["chat"] = MoHinhChat(bo_sinh, bo_sinh.chat_template)
    trang_thai["ten"] = Path(cau_hinh["mo_hinh"]).stem
    doan = doc_thu_muc(Path(cau_hinh["kien_thuc"]))
    trang_thai["kho"] = KhoKienThuc(doan, NhungE5(cau_hinh["embedding"], cau_hinh["luong"]))
    if cau_hinh.get("prompt"):
        lam_nong(trang_thai["chat"], Path(cau_hinh["prompt"]))
    log.info("Sẵn sàng sau %.1f s: mô hình %s, đoạn %s", time.perf_counter() - t0, trang_thai["ten"],
             trang_thai["kho"].so_doan)


@asynccontextmanager
async def vong_doi(_: FastAPI):
    if not TRANG_THAI:  # test gán sẵn bản giả
        khoi_tao(TRANG_THAI, CAU_HINH)
    yield


app = FastAPI(title="TheHos ai-model", version="1.0.0", lifespan=vong_doi)


@app.get("/health")
def health():
    return {"status": "UP", "mo_hinh": TRANG_THAI.get("ten"), "so_doan": TRANG_THAI["kho"].so_doan}


@app.post("/v1/chat/completions")
def chat(yc: YeuCauChat):
    t0 = time.perf_counter()
    het_han = None if yc.thoi_gian_toi_da_s is None else time.monotonic() + yc.thoi_gian_toi_da_s
    try:
        kq = TRANG_THAI["chat"].chat([m.model_dump(exclude_none=True) for m in yc.messages], yc.tools,
                                     yc.max_tokens, yc.temperature, het_han)
    except HetGio as e:
        log.info("chat: bỏ (%s) sau %.1f s", e, time.perf_counter() - t0)
        raise HTTPException(504, "Quá hạn chờ mô hình") from e
    log.info("chat: prompt %d token, sinh %d token, %d công cụ, %.2f s (chờ %.2f, chuẩn bị %.2f, suy luận %.2f)",
             kq.token_prompt, kq.token_sinh, len(kq.goi_cong_cu), time.perf_counter() - t0,
             kq.giay_cho, kq.giay_chuan_bi, kq.giay_suy_luan)
    tin = {"role": "assistant", "content": kq.noi_dung or None}
    if kq.goi_cong_cu:
        tin["tool_calls"] = kq.goi_cong_cu
    return {
        "id": "chatcmpl-" + uuid.uuid4().hex[:16],
        "object": "chat.completion",
        "created": int(time.time()),
        "model": TRANG_THAI.get("ten"),
        "choices": [{"index": 0, "message": tin, "finish_reason": kq.ly_do_dung}],
        "usage": {"prompt_tokens": kq.token_prompt, "completion_tokens": kq.token_sinh,
                  "total_tokens": kq.token_prompt + kq.token_sinh},
    }


@app.post("/v1/tim-kiem")
def tim_kiem(yc: YeuCauTimKiem):
    sai = [pv for pv in yc.pham_vi if pv not in PHAM_VI]
    if sai:
        raise HTTPException(400, f"Phạm vi không hợp lệ: {sai}")
    ket_qua = TRANG_THAI["kho"].tim(yc.cau_hoi, yc.pham_vi, yc.k)
    return {"ket_qua": [{"tai_lieu": d.tai_lieu, "tieu_de": d.tieu_de, "noi_dung": d.noi_dung,
                         "pham_vi": d.pham_vi, "diem": round(s, 4)} for d, s in ket_qua]}
