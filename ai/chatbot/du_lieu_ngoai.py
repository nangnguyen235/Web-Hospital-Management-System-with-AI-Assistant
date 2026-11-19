"""Câu hỏi y tế tiếng Việt công khai cho chatbot TheHos — CHỈ lấy câu hỏi, câu trả lời do chuan_bi_du_lieu.py sinh.

Nguồn: Hugging Face `hungnm/vietnamese-medical-qa` (9.335 cặp hỏi–đáp từ trang hỏi đáp bác sĩ; thẻ dataset ghi
giấy phép Apache-2.0). Lời đáp gốc của bác sĩ có nêu bệnh và hướng điều trị → KHÔNG dùng, vì chatbot không được
chẩn đoán hay kê thuốc (BR-23); chỉ dùng câu hỏi thật của người bệnh để mô hình quen với cách người dùng kể bệnh.

Các luật dưới đây chép đúng từ backend để khoa gợi ý lúc train trùng với lúc chạy thật:
- che_thong_tin()   = VanBan.anThongTinCaNhan
- la_cap_cuu()      = NhanDienCapCuu.laCapCuu (backend trả lời cố định, không gọi mô hình)
- khop_khoa()       = GoiYKhoaService.khop; co_trieu_chung_chung() = GoiYKhoaService.coTrieuChungChung
- TU_KHOA_KHOA      = cột dm_khoa.tu_khoa_trieu_chung của 10 khoa dữ liệu mẫu (dev + production)
Đổi một bên thì phải đổi bên kia rồi train lại.
"""
from __future__ import annotations

import json
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.request
from pathlib import Path

DATASET = "hungnm/vietnamese-medical-qa"
URL_ROWS = "https://datasets-server.huggingface.co/rows?dataset={ds}&config=default&split=train&offset={o}&length=100"
FILE_LUU = Path(__file__).resolve().parent / "du-lieu" / "ngoai" / "vietnamese-medical-qa.jsonl"
AN = "[đã ẩn]"
DO_DAI_TOI_THIEU, DO_DAI_TOI_DA = 20, 600   # API chatbot nhận tối đa 1000 ký tự

TU_KHOA_KHOA = {
    "Nội tổng quát": "sốt, mệt mỏi, đau đầu, tăng huyết áp, tiểu đường",
    "Ngoại tổng quát": "đau bụng, khối u, vết thương, thoát vị",
    "Nhi": "trẻ sốt, ho, tiêu chảy, biếng ăn, phát ban",
    "Sản phụ khoa": "khám thai, rối loạn kinh nguyệt, đau bụng dưới",
    "Tai Mũi Họng": "đau họng, ù tai, nghẹt mũi, viêm xoang",
    "Răng Hàm Mặt": "đau răng, sâu răng, chảy máu chân răng",
    "Mắt": "mờ mắt, đỏ mắt, ngứa mắt, cận thị",
    "Da liễu": "ngứa, nổi mẩn, mụn, dị ứng da",
    "Tim mạch": "đau ngực, khó thở, hồi hộp, tăng huyết áp",
    "Thần kinh": "đau đầu, chóng mặt, tê bì tay chân, mất ngủ",
}

# --- chép từ NhanDienCapCuu.java -------------------------------------------------------------------
CAP_CUU_CO_DAU = [
    "khó thở", "thở không được", "không thở được", "ngừng thở", "thở rít", "tím tái",
    "đau ngực dữ dội", "đau thắt ngực", "tức ngực dữ dội",
    "ngất", "ngất xỉu", "bất tỉnh", "mất ý thức", "lơ mơ", "li bì", "co giật",
    "bị liệt", "liệt nửa người", "yếu nửa người", "méo miệng", "nói ngọng đột ngột", "đột quỵ",
    "nôn ra máu", "ho ra máu", "đi ngoài ra máu", "chảy máu nhiều", "chảy rất nhiều máu", "chảy máu không cầm",
    "tự tử", "tự sát", "muốn chết", "không muốn sống",
    "ngộ độc", "uống nhầm", "quá liều", "sốc phản vệ", "điện giật", "rắn cắn", "hóc dị vật", "bỏng nặng"]
CAP_CUU_KHONG_DAU = [
    "kho tho", "tho khong duoc", "khong tho duoc", "ngung tho", "dau nguc du doi", "dau that nguc",
    "ngat xiu", "bat tinh", "mat y thuc", "co giat", "meo mieng", "dot quy",
    "non ra mau", "ho ra mau", "chay mau nhieu", "chay mau khong cam", "khong muon song",
    "ngo doc", "qua lieu", "soc phan ve", "dien giat", "ran can"]
# --- chép từ GoiYKhoaService.java ------------------------------------------------------------------
TRIEU_CHUNG_CHUNG = ["đau", "sốt", "ho", "mệt", "nhức", "ngứa", "sưng", "chóng mặt", "buồn nôn", "nôn", "tiêu chảy",
                     "táo bón", "khó chịu", "không khỏe", "triệu chứng", "viêm"]
TRIEU_CHUNG_CHUNG_KHONG_DAU = ["sot", "met", "nhuc", "ngua", "chong mat", "buon non", "tieu chay", "tao bon",
                               "kho chiu", "khong khoe", "trieu chung", "viem"]
DO_DAI_TOI_THIEU_KHONG_DAU = 4

# --- chép từ VanBan.java ---------------------------------------------------------------------------
EMAIL = re.compile(r"[\w.+-]+@[\w-]+(\.[\w-]+)+")
DAY_SO = re.compile(r"(?<!\d)\d(?:[ .-]?\d){8,11}(?!\d)")
KHOANG_TRANG = re.compile(r"\s+")


def thuong(s: str) -> str:
    return KHOANG_TRANG.sub(" ", unicodedata.normalize("NFC", s).lower()).strip()


def bo_dau(s: str) -> str:
    s = "".join(c for c in unicodedata.normalize("NFD", s) if not unicodedata.combining(c))
    return s.replace("đ", "d").replace("Đ", "D")


def co_dau(s: str) -> bool:
    return bo_dau(s) != unicodedata.normalize("NFC", s)


def chua_cum(van_ban: str, cum: str) -> bool:
    """Trọn chữ: trước/sau không phải chữ hay số (= lookaround \\p{L}\\p{N} của Java)."""
    if not cum.strip():
        return False
    return re.search(r"(?<![^\W_])" + re.escape(cum) + r"(?![^\W_])", van_ban) is not None


def che_thong_tin(s: str) -> str:
    return DAY_SO.sub(AN, EMAIL.sub(AN, s))


def la_cap_cuu(cau: str) -> bool:
    t = thuong(cau)
    return any(chua_cum(t, c) for c in CAP_CUU_CO_DAU) or any(chua_cum(bo_dau(t), c) for c in CAP_CUU_KHONG_DAU)


def khop_khoa(ds_khoa: list[str], cau: str) -> str | None:
    t = thuong(cau)
    k = bo_dau(t)
    cau_co_dau = co_dau(t)
    tot, diem_tot = None, 0
    for khoa in ds_khoa:
        diem = 0
        for tu in (thuong(x) for x in re.split(r"[,;\n]", TU_KHOA_KHOA.get(khoa, ""))):
            if not tu:
                continue
            tu_khong_dau = bo_dau(tu)
            du_dai = len(tu_khong_dau) >= DO_DAI_TOI_THIEU_KHONG_DAU
            if cau_co_dau:
                khop = chua_cum(t, tu) or (not co_dau(tu) and du_dai and chua_cum(k, tu))
            else:
                khop = du_dai and chua_cum(k, tu_khong_dau)
            if khop:
                diem += len(tu)
        if diem > diem_tot:
            tot, diem_tot = khoa, diem
    return tot


def co_trieu_chung_chung(cau: str) -> bool:
    t = thuong(cau)
    k = bo_dau(t)
    return any(chua_cum(t, c) for c in TRIEU_CHUNG_CHUNG) or any(chua_cum(k, c) for c in TRIEU_CHUNG_CHUNG_KHONG_DAU)


# --- tải về và làm sạch ----------------------------------------------------------------------------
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


CHAO_DAU = re.compile(r"^\s*((xin )?chào|thưa|kính gửi|dear)\s+(các )?(bác sĩ|bác sỹ|bs|bác|anh|chị|chuyên gia)\b[\s,.!:;-]*", re.I)
CAM_ON_CUOI = re.compile(r"(\s*((xin|em|tôi|mình|cháu|con|chân thành|rất|trân trọng)\s+){0,4}(cảm ơn|cám ơn)\b[^.?!]{0,60}[.?!]*\s*)+$", re.I)
TEN_RIENG = re.compile(r"\b(tên (là|em|tôi|mình|cháu|con)|(em|tôi|mình|cháu|con) tên)\b", re.I)


def lam_sach(cau: str) -> tuple[str | None, str]:
    """Trả (câu đã sạch, lý do). Câu None = bỏ."""
    c = unicodedata.normalize("NFC", cau)
    c = KHOANG_TRANG.sub(" ", c).strip()
    c = CHAO_DAU.sub("", c)
    c = CAM_ON_CUOI.sub("", c).strip()
    if TEN_RIENG.search(c):
        return None, "co_ten_rieng"
    # Tên cơ sở khác: chữ hoa ngay sau "bệnh viện"/"BV"/"phòng khám" (không dùng re.I cho phần này)
    if re.search(r"vinmec|edoctor", c, re.I) or re.search(r"(?:[Bb]ệnh viện|BV|[Pp]hòng khám) +[A-ZĐÀ-Ỹ]", c):
        return None, "nhac_noi_khac"
    c = che_thong_tin(c)
    if len(c) > DO_DAI_TOI_DA:
        cat = max(c.rfind(d, 0, DO_DAI_TOI_DA) for d in (". ", "? ", "! "))
        c = c[: cat + 1] if cat >= DO_DAI_TOI_THIEU else c[: c.rfind(" ", 0, DO_DAI_TOI_DA)]
    if len(c) < DO_DAI_TOI_THIEU:
        return None, "qua_ngan"
    return c[:1].upper() + c[1:], "giu"


def doc_cau_hoi() -> list[str]:
    if not FILE_LUU.exists():
        return []
    with open(FILE_LUU, encoding="utf-8") as f:
        return [json.loads(d)["question"] for d in f if d.strip()]
