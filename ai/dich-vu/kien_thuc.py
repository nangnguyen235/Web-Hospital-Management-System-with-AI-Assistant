"""RAG quy mô nhỏ cho ai-model: đọc tài liệu Markdown, cắt đoạn, embedding multilingual-e5-small (ONNX),
FAISS IndexFlatIP — MỖI PHẠM VI MỘT CHỈ MỤC, nên đoạn ngoài phạm vi được phép không bao giờ được chấm điểm.

Phạm vi do backend gửi theo vai trò trong JWT (bệnh nhân chỉ CONG_KHAI); dịch vụ này không biết người dùng là ai.
"""
from __future__ import annotations

import re
from dataclasses import dataclass
from pathlib import Path
from typing import Protocol

import numpy as np

PHAM_VI = ("CONG_KHAI", "BAC_SI", "NOI_BO")
DO_DAI_DOAN = 600  # ký tự; tài liệu ngắn, cắt theo tiêu đề rồi theo đoạn văn


@dataclass(frozen=True)
class Doan:
    tai_lieu: str
    tieu_de: str
    noi_dung: str
    pham_vi: str


def doc_front_matter(van_ban: str) -> tuple[dict[str, str], str]:
    """Front-matter tối giản dạng `khoa: gia tri` giữa hai dòng `---` (không cần PyYAML)."""
    if not van_ban.startswith("---"):
        return {}, van_ban
    phan = van_ban.split("\n---", 1)
    if len(phan) < 2:
        return {}, van_ban
    meta = {}
    for dong in phan[0].splitlines()[1:]:
        if ":" in dong:
            k, v = dong.split(":", 1)
            meta[k.strip()] = v.strip().strip('"')
    return meta, phan[1].lstrip("-\n")


def cat_doan(ten: str, van_ban: str, pham_vi: str, tieu_de_tai_lieu: str) -> list[Doan]:
    """Cắt theo tiêu đề `#`/`##`/`###`; mục dài thì gộp các đoạn văn tới khoảng DO_DAI_DOAN ký tự."""
    ds: list[Doan] = []
    tieu_de, dong_muc = tieu_de_tai_lieu, []

    def xong_muc():
        noi_dung = "\n".join(dong_muc).strip()
        if not noi_dung:
            return
        bo = ""
        for dv in re.split(r"\n\s*\n", noi_dung):
            if bo and len(bo) + len(dv) > DO_DAI_DOAN:
                ds.append(Doan(ten, tieu_de, bo.strip(), pham_vi))
                bo = ""
            bo += dv + "\n\n"
        if bo.strip():
            ds.append(Doan(ten, tieu_de, bo.strip(), pham_vi))

    for dong in van_ban.splitlines():
        m = re.match(r"^#{1,3}\s+(.*)", dong)
        if m:
            xong_muc()
            tieu_de, dong_muc = m.group(1).strip(), []
        else:
            dong_muc.append(dong)
    xong_muc()
    return ds


def doc_thu_muc(goc: Path) -> list[Doan]:
    """`<goc>/<pham-vi>/*.md`; phạm vi lấy từ front-matter nếu có, không thì theo tên thư mục."""
    ds: list[Doan] = []
    for tep in sorted(goc.rglob("*.md")):
        meta, than = doc_front_matter(tep.read_text(encoding="utf-8"))
        pham_vi = meta.get("pham_vi") or tep.parent.name.upper().replace("-", "_")
        if pham_vi not in PHAM_VI:
            raise ValueError(f"{tep}: phạm vi '{pham_vi}' không hợp lệ (chỉ {PHAM_VI})")
        ds += cat_doan(tep.stem, than, pham_vi, meta.get("tieu_de", tep.stem))
    return ds


class BoNhung(Protocol):
    def ma_hoa(self, van_ban: list[str]) -> np.ndarray: ...


class NhungE5:
    """multilingual-e5-small (MIT) bản ONNX lượng tử hóa: mean pooling + chuẩn hóa L2."""

    def __init__(self, thu_muc: str, so_luong: int = 2):
        import onnxruntime as ort
        from tokenizers import Tokenizer

        self.tok = Tokenizer.from_file(str(Path(thu_muc) / "tokenizer.json"))
        self.tok.enable_truncation(512)
        self.tok.enable_padding()
        tc = ort.SessionOptions()
        tc.intra_op_num_threads = so_luong
        self.phien = ort.InferenceSession(str(Path(thu_muc) / "model_quantized.onnx"), tc,
                                          providers=["CPUExecutionProvider"])
        self.ten_vao = {i.name for i in self.phien.get_inputs()}

    def ma_hoa(self, van_ban: list[str]) -> np.ndarray:
        kq = []
        for i in range(0, len(van_ban), 16):
            enc = self.tok.encode_batch(van_ban[i:i + 16])
            ids = np.array([e.ids for e in enc], dtype=np.int64)
            mask = np.array([e.attention_mask for e in enc], dtype=np.int64)
            vao = {"input_ids": ids, "attention_mask": mask}
            if "token_type_ids" in self.ten_vao:
                vao["token_type_ids"] = np.zeros_like(ids)
            an = self.phien.run(None, vao)[0]
            m = mask[..., None].astype(np.float32)
            v = (an * m).sum(1) / np.clip(m.sum(1), 1e-9, None)
            kq.append(v / np.clip(np.linalg.norm(v, axis=1, keepdims=True), 1e-9, None))
        return np.vstack(kq).astype(np.float32)


class KhoKienThuc:
    def __init__(self, doan: list[Doan], bo_nhung: BoNhung):
        import faiss

        self._bo_nhung = bo_nhung
        self._chi_muc: dict[str, tuple[object, list[Doan]]] = {}
        for pv in PHAM_VI:
            ds = [d for d in doan if d.pham_vi == pv]
            if not ds:
                continue
            vec = bo_nhung.ma_hoa([f"passage: {d.tieu_de}. {d.noi_dung}" for d in ds])
            cm = faiss.IndexFlatIP(vec.shape[1])
            cm.add(vec)
            self._chi_muc[pv] = (cm, ds)

    @property
    def so_doan(self) -> dict[str, int]:
        return {pv: len(ds) for pv, (_, ds) in self._chi_muc.items()}

    def tim(self, cau_hoi: str, pham_vi: list[str], k: int = 3, diem_toi_thieu: float = 0.0) -> list[tuple[Doan, float]]:
        hop_le = [pv for pv in dict.fromkeys(pham_vi) if pv in self._chi_muc]
        if not hop_le or not cau_hoi.strip():
            return []
        q = self._bo_nhung.ma_hoa([f"query: {cau_hoi}"])
        kq: list[tuple[Doan, float]] = []
        for pv in hop_le:
            cm, ds = self._chi_muc[pv]
            diem, chi_so = cm.search(q, min(k, len(ds)))
            kq += [(ds[i], float(s)) for s, i in zip(diem[0], chi_so[0]) if i >= 0 and s >= diem_toi_thieu]
        return sorted(kq, key=lambda x: -x[1])[:k]
