"""Câu hỏi y tế tiếng Việt công khai cho chatbot TheHos: tải → làm sạch → gắn nhãn như backend sẽ xử lý.

Nguồn: Hugging Face `hungnm/vietnamese-medical-qa` (9.335 cặp hỏi–đáp từ trang hỏi đáp bác sĩ; thẻ dataset ghi
giấy phép Apache-2.0). CHỈ lấy câu hỏi: lời đáp gốc của bác sĩ có nêu bệnh và hướng điều trị, mà chatbot không được
chẩn đoán hay kê thuốc (BR-23) → câu trả lời do sinh_du_lieu.py sinh theo luật an toàn.
Nhãn (cấp cứu / khoa) tính bằng luat_backend.py — đúng luật backend — nên khoa lúc train trùng khoa lúc chạy thật.
"""
from __future__ import annotations

import json
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.request
from collections import Counter
from pathlib import Path

import luat_backend as luat

DATASET = "hungnm/vietnamese-medical-qa"
URL_ROWS = "https://datasets-server.huggingface.co/rows?dataset={ds}&config=default&split=train&offset={o}&length=100"
FILE_LUU = Path(__file__).resolve().parent / "du-lieu" / "ngoai" / "vietnamese-medical-qa.jsonl"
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


# ---------------------------------------------------------------------------------------------------- tải về
def tai_ve() -> None:
    """Tải câu hỏi (bỏ câu trả lời) qua API công khai của Hugging Face, lưu ra FILE_LUU. Không cần thư viện ngoài."""
    FILE_LUU.parent.mkdir(parents=True, exist_ok=True)
    cau_hoi, offset, tong = [], 0, None
    while tong is None or offset < tong:
        url = URL_ROWS.format(ds=DATASET.replace("/", "%2F"), o=offset)
        for lan in range(6):
            try:
                req = urllib.request.Request(url, headers={"User-Agent": "thehos-chuan-bi-du-lieu"})
                with urllib.request.urlopen(req, timeout=60) as r:
                    d = json.loads(r.read().decode("utf-8"))
                break
            except (urllib.error.URLError, TimeoutError) as e:
                if lan == 5:
                    sys.exit(f"Không tải được {DATASET} (offset {offset}): {e}")
                # 429 = gọi quá nhanh: chờ theo Retry-After (nếu có), không thì 30 s, 60 s, ...
                cho = 30 * (lan + 1) if getattr(e, "code", None) == 429 else 3 * (lan + 1)
                if getattr(e, "headers", None) and e.headers.get("Retry-After", "").isdigit():
                    cho = int(e.headers["Retry-After"]) + 1
                print(f"\n  lỗi {e} — chờ {cho} s rồi thử lại", flush=True)
                time.sleep(cho)
        time.sleep(1)   # tránh bị giới hạn tần suất (429)
        tong = d["num_rows_total"]
        cau_hoi += [hang["row"]["question"] for hang in d["rows"] if hang["row"].get("question")]
        offset += 100
        print(f"\rTải {DATASET}: {min(offset, tong)}/{tong}", end="", flush=True)
    with open(FILE_LUU, "w", encoding="utf-8", newline="\n") as f:
        for c in cau_hoi:
            f.write(json.dumps({"question": c}, ensure_ascii=False) + "\n")
    print(f"\nĐã lưu {len(cau_hoi)} câu hỏi vào {FILE_LUU}")


def doc_cau_hoi() -> list[str]:
    if not FILE_LUU.exists():
        return []
    with open(FILE_LUU, encoding="utf-8") as f:
        return [json.loads(d)["question"] for d in f if d.strip()]


# ---------------------------------------------------------------------------------------------------- làm sạch, gắn nhãn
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


def gan_nhan(ten_khoa: list[str], khoa_mac_dinh: str) -> tuple[dict[tuple[str, str | None], list[str]], dict[str, int], int]:
    """Làm sạch, bỏ trùng, gắn nhãn mọi câu đã tải.
    Trả (câu theo nhóm (loai, khoa), số câu theo lý do giữ/bỏ, số câu gốc)."""
    cau_goc = doc_cau_hoi()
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
