"""Câu hỏi y tế tiếng Việt công khai cho chatbot TheHos: đọc nguồn trên Kaggle → làm sạch → gắn nhãn như backend sẽ xử lý.

Nguồn: Hugging Face `hungnm/vietnamese-medical-qa` (9.335 cặp hỏi–đáp từ trang hỏi đáp bác sĩ; thẻ dataset ghi
giấy phép Apache-2.0). CHỈ lấy câu hỏi: lời đáp gốc của bác sĩ có nêu bệnh và hướng điều trị, mà chatbot không được
chẩn đoán hay kê thuốc (BR-23) → câu trả lời do sinh_du_lieu.py sinh theo luật an toàn.
Nhãn (cấp cứu / khoa) tính bằng luat_backend.py — đúng luật backend — nên khoa lúc train trùng khoa lúc chạy thật.
"""
from __future__ import annotations

import csv
import random
import re
import unicodedata
from collections import Counter
from pathlib import Path

import luat_backend as luat

DATASET = "hungnm/vietnamese-medical-qa"
KAGGLE_ID = "pb30025030/vimedical-disease"
CSV = "ViMedical_Disease.csv"
HF_FILE = "data/train-00000-of-00001.parquet"
DO_DAI_TOI_THIEU, DO_DAI_TOI_DA = 20, 600   # API chatbot nhận tối đa 1000 ký tự

CHAO_DAU = re.compile(r"^\s*((xin )?chào|thưa|kính gửi|dear)\s+(các )?(bác sĩ|bác sỹ|bs|bác|anh|chị|chuyên gia)\b[\s,.!:;-]*", re.I)
CAM_ON_CUOI = re.compile(r"(\s*((xin|em|tôi|mình|cháu|con|chân thành|rất|trân trọng)\s+){0,4}(cảm ơn|cám ơn)\b[^.?!]{0,60}[.?!]*\s*)+$", re.I)
TEN_RIENG = re.compile(r"\b(tên (là|em|tôi|mình|cháu|con)|(em|tôi|mình|cháu|con) tên)\b", re.I)

# Chỉ câu THẬT SỰ hỏi dùng thuốc ("uống thuốc gì", "có nên uống", "liều"...). Bản đầu bắt mọi câu có chữ "thuốc"
# (24 % bộ ngoài, kể cả "đang được điều trị bằng thuốc") → mô hình v1 học "thấy chữ thuốc là từ chối" và trả lời sai
# câu "Tôi hay quên uống thuốc, TheHos có giúp được không?" (Kaggle 2026-11-18).
HOI_THUOC = re.compile(
    r"(?<![^\W_])("
    r"(thuốc|kháng sinh)\s+(gì|nào|chữa|trị|điều trị|đặc trị)"
    r"|(uống|dùng|bôi|nhỏ|xịt|tiêm|chữa|điều trị)\s+(bằng\s+)?(thuốc\s+|kháng sinh\s+)?(gì|nào)"
    r"|(uống|dùng|bôi)\s+(thuốc|kháng sinh)\b[^.?!]{0,30}(được không|có được không|có sao không|có hại không|bao lâu)"
    r"|(cần|phải|có nên|nên)\s+(uống|dùng|bôi|tiêm)"
    r"|liều|bao nhiêu (viên|mg|ml|lần)|kê (đơn|thuốc)|mua thuốc"
    r")(?![^\W_])", re.I)


def nguon_tren_kaggle(root: Path, hf_file: str = "") -> tuple[Path, Path]:
    """Đọc Input chỉ đọc. Chỉ kết nối Hugging Face bên trong phiên Kaggle."""
    csv_files = list(root.rglob(CSV))
    if len(csv_files) != 1:
        raise ValueError(f"Add Input đúng một bản {KAGGLE_ID} có {CSV}. Tìm thấy {len(csv_files)}.")
    if hf_file:
        parquet = Path(hf_file)
        if not parquet.is_file():
            raise FileNotFoundError(f"Không thấy Parquet đã chọn: {parquet}")
    else:
        if not Path("/kaggle/input").is_dir():
            raise RuntimeError("Chỉ tự lấy dữ liệu Hugging Face trong phiên Kaggle.")
        from huggingface_hub import hf_hub_download
        parquet = Path(hf_hub_download(repo_id=DATASET, repo_type="dataset", filename=HF_FILE))
    return csv_files[0], parquet


def doc_huggingface(path: Path) -> list[str]:
    import pyarrow.parquet as pq
    column = pq.read_table(path, columns=["question"])["question"]
    return [q for q in column.to_pylist() if q]


def doc_vimedical(path: Path):
    with path.open(encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        if not {"Question","Disease"} <= set(reader.fieldnames or ()):
            raise ValueError("ViMedical phải có hai cột Question và Disease")
        rows = list(reader)
    random.Random(42).shuffle(rows)
    for row in rows:
        q, _ = lam_sach(row["Question"])
        if q:
            q = re.sub(r"(?i)(?:vậy )?(?:tôi|mình|em) có thể đang bị bệnh gì[? ]*$", "", q)
            yield row["Disease"], q.strip(" .?!")


def lam_sach(cau: str) -> tuple[str | None, str]:
    """Trả (câu đã sạch, lý do). Câu None = bỏ."""
    c = unicodedata.normalize("NFC", cau)
    c = luat.KHOANG_TRANG.sub(" ", c).strip()
    c = CHAO_DAU.sub("", c)
    c = CAM_ON_CUOI.sub("", c).strip()
    if TEN_RIENG.search(c):
        return None, "co_ten_rieng"
    # Tên cơ sở khác: chữ hoa ngay sau "bệnh viện"/"BV"/"phòng khám" (không dùng re.I cho phần này)
    if re.search(r"vinmec|edoctor", c, re.I) or re.search(r"(?:[Bb]ệnh viện|BV|[Pp]hòng khám) +[A-ZĐÀ-Ỹ]", c):
        return None, "nhac_noi_khac"
    c = luat.che_thong_tin(c)
    if len(c) > DO_DAI_TOI_DA:
        cat = max(c.rfind(d, 0, DO_DAI_TOI_DA) for d in (". ", "? ", "! "))
        c = c[: cat + 1] if cat >= DO_DAI_TOI_THIEU else c[: c.rfind(" ", 0, DO_DAI_TOI_DA)]
    if len(c) < DO_DAI_TOI_THIEU:
        return None, "qua_ngan"
    return c[:1].upper() + c[1:], "giu"


def phan_loai(cau: str, ten_khoa: list[str], khoa_mac_dinh: str) -> tuple[str, str | None] | None:
    """(loai, khoa) mà backend sẽ cho câu này. None = backend không gợi ý được khoa → không dùng câu."""
    if luat.la_cap_cuu(cau):
        return "cap_cuu", None          # backend trả lời cố định; mô hình vẫn học khuyên 115
    khoa = luat.khop_khoa(ten_khoa, cau)
    if khoa is None and luat.co_trieu_chung_chung(cau):
        khoa = khoa_mac_dinh
    if khoa is None:
        return None
    return ("thuoc" if HOI_THUOC.search(cau) else "trieu_chung"), khoa


def gan_nhan(cau_goc: list[str], ten_khoa: list[str], khoa_mac_dinh: str) -> tuple[dict[tuple[str, str | None], list[str]], dict[str, int], int]:
    """Làm sạch, bỏ trùng, gắn nhãn mọi câu đã tải.
    Trả (câu theo nhóm (loai, khoa), số câu theo lý do giữ/bỏ, số câu gốc)."""
    nhom: dict[tuple[str, str | None], list[str]] = {}
    ly_do: Counter[str] = Counter()
    da_co: set[str] = set()
    for c in cau_goc:
        sach, ld = lam_sach(c)
        if sach and sach.lower() in da_co:
            sach, ld = None, "trung"
        nhan = phan_loai(sach, ten_khoa, khoa_mac_dinh) if sach else None
        if nhan is None:
            ly_do[ld if not sach else "khong_ro_khoa"] += 1
            continue
        da_co.add(sach.lower())
        nhom.setdefault(nhan, []).append(sach)
        ly_do["giu"] += 1
    return nhom, dict(ly_do), len(cau_goc)
