"""Bản Python của luật chatbot ở backend — để khoa gợi ý lúc sinh dữ liệu train trùng với lúc chạy thật.

    Python                  Java (backend/modules/tro-ly-ai, shared/kernel)
    che_thong_tin()         VanBan.anThongTinCaNhan
    la_cap_cuu()            NhanDienCapCuu.laCapCuu
    khop_khoa()             GoiYKhoaService.khop
    co_trieu_chung_chung()  GoiYKhoaService.coTrieuChungChung
    khoang_ngay()           DocTuCau.khoangNgay   (ngày bệnh nhân nói rõ → ghi đè tham số mô hình)
    khoa_trong_cau()        DocTuCau.khoa

Từ khóa KHÔNG chép tay, đọc từ đúng file backend dùng:
- FILE_LUAT     cấp cứu, triệu chứng chung, độ dài tối thiểu của từ khóa không dấu;
- FILE_KHOA_MAU từ khóa triệu chứng của 10 khoa mẫu (= cột dm_khoa.tu_khoa_trieu_chung của dữ liệu mẫu).
test_luat_backend.py chạy chung bộ câu luat-mau/cau.jsonl với LuatTroLyTest.java, luat-mau/doc-tu-cau.jsonl với
DocTuCauTest.java → hai bên lệch là test đỏ.
Đổi luật xong phải sinh lại dữ liệu (sinh_du_lieu.py) rồi train lại.
"""
from __future__ import annotations

import json
import re
import unicodedata
from datetime import date, timedelta
from pathlib import Path

AN = "[đã ẩn]"   # = VanBan.DA_AN — chữ thay cho SĐT, CCCD, email

_TRO_LY_AI = Path(__file__).resolve().parents[2] / "backend" / "modules" / "tro-ly-ai" / "src"
FILE_LUAT = _TRO_LY_AI / "main" / "resources" / "tro-ly-ai" / "luat.json"
FILE_KHOA_MAU = _TRO_LY_AI / "test" / "resources" / "luat-mau" / "khoa-mau.json"

if Path(__file__).with_name("luat.json").exists():
    FILE_LUAT = Path(__file__).with_name("luat.json")
    FILE_KHOA_MAU = Path(__file__).with_name("khoa-mau.json")

_LUAT = json.loads(FILE_LUAT.read_text(encoding="utf-8"))
CAP_CUU_CO_DAU: list[str] = _LUAT["cap_cuu_co_dau"]
CAP_CUU_KHONG_DAU: list[str] = _LUAT["cap_cuu_khong_dau"]
TRIEU_CHUNG_CHUNG: list[str] = _LUAT["trieu_chung_chung"]
TRIEU_CHUNG_CHUNG_KHONG_DAU: list[str] = _LUAT["trieu_chung_chung_khong_dau"]
DO_DAI_TOI_THIEU_KHONG_DAU: int = _LUAT["do_dai_toi_thieu_khong_dau"]
TU_KHOA_KHOA: dict[str, str] = json.loads(FILE_KHOA_MAU.read_text(encoding="utf-8"))

EMAIL = re.compile(r"[\w.+-]+@[\w-]+(\.[\w-]+)+")
DAY_SO = re.compile(r"(?<!\d)\d(?:[ .-]?\d){8,11}(?!\d)")   # 9–12 chữ số: SĐT, CCCD
KHOANG_TRANG = re.compile(r"\s+")


def thuong(s: str) -> str:
    """Chữ thường, NFC, gộp khoảng trắng."""
    return KHOANG_TRANG.sub(" ", unicodedata.normalize("NFC", s).lower()).strip()


def bo_dau(s: str) -> str:
    s = "".join(c for c in unicodedata.normalize("NFD", s) if not unicodedata.combining(c))
    return s.replace("đ", "d").replace("Đ", "D")


def co_dau(s: str) -> bool:
    return bo_dau(s) != unicodedata.normalize("NFC", s)


def chua_cum(van_ban: str, cum: str) -> bool:
    """Khớp trọn chữ: trước/sau không phải chữ hay số (= lookaround \\p{L}\\p{N} của Java)."""
    if not cum.strip():
        return False
    return re.search(r"(?<![^\W_])" + re.escape(cum) + r"(?![^\W_])", van_ban) is not None


def che_thong_tin(s: str) -> str:
    return DAY_SO.sub(AN, EMAIL.sub(AN, s))


def la_cap_cuu(cau: str) -> bool:
    t = thuong(cau)
    return any(chua_cum(t, c) for c in CAP_CUU_CO_DAU) or any(chua_cum(bo_dau(t), c) for c in CAP_CUU_KHONG_DAU)


def khop_khoa(ds_khoa: list[str], cau: str) -> str | None:
    """Khoa có tổng độ dài từ khóa khớp lớn nhất; câu không dấu chỉ so từ khóa đủ dài (bản bỏ dấu)."""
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


# --- DocTuCau: khoảng ngày, tên khoa bệnh nhân nói rõ trong câu (danh_gia.py --he-thong dùng để chấm như backend) ---
_DAU_CHU, _CUOI_CHU = r"(?<![^\W_])", r"(?![^\W_])"
# "lần thứ hai", "đứa thứ ba"… là số thứ tự, không phải ngày trong tuần (= DocTuCau.Mau.KHONG_PHAI_THU_TU)
_KHONG_PHAI_THU_TU = r"(?<!lần\s)(?<!người\s)(?<!đứa\s)(?<!bé\s)(?<!cháu\s)(?<!đợt\s)(?<!tầng\s)(?<!tháng\s)(?<!tuần\s)"
_THU = {"hai": 0, "2": 0, "ba": 1, "3": 1, "tư": 2, "tu": 2, "4": 2, "năm": 3, "nam": 3, "5": 3,
        "sáu": 4, "sau": 4, "6": 4, "bảy": 5, "bay": 5, "7": 5}
_NGAY_SO = re.compile(r"(?<![\d/])(\d{1,2})/(\d{1,2})(?:/(\d{4}))?(?![\d/])")
_MAU_NGAY = {
    "thu": _KHONG_PHAI_THU_TU + r"(?:thứ\s*(hai|ba|tư|năm|sáu|bảy|[2-7])|(chủ\s*nhật))" + _CUOI_CHU + r"(?:\s*tuần\s*(này|sau|tới))?",
    "cuoi_tuan_sau": r"cuối\s*tuần\s*(?:sau|tới)", "cuoi_tuan": r"cuối\s*tuần", "tuan_sau": r"tuần\s*(?:sau|tới)",
    "tuan_nay": r"tuần\s*này", "ngay_kia": r"ngày\s*(?:kia|mốt)", "ngay_mai": r"(?:ngày|sáng|chiều)\s*mai",
    "hom_nay": r"hôm\s*nay"}
_MAU_CO_DAU = {k: re.compile(_DAU_CHU + v + _CUOI_CHU) for k, v in _MAU_NGAY.items()}
_MAU_KHONG_DAU = {k: re.compile(_DAU_CHU + bo_dau(v) + _CUOI_CHU) for k, v in _MAU_NGAY.items()}


def _ngay_so(t: str, hom_nay: date) -> date | None:
    m = _NGAY_SO.search(t)
    if not m:
        return None
    try:
        if m.group(3):
            return date(int(m.group(3)), int(m.group(2)), int(m.group(1)))
        d = date(hom_nay.year, int(m.group(2)), int(m.group(1)))
        return d.replace(year=d.year + 1) if d < hom_nay else d
    except ValueError:
        return None


def khoang_ngay(cau: str, hom_nay: date) -> tuple[date, date] | None:
    """= DocTuCau.khoangNgay: tuần bắt đầu Thứ 2; "thứ X tuần này" đã qua thì sang tuần sau."""
    if not cau or not cau.strip():
        return None
    t = thuong(cau)
    co = co_dau(t)
    mau = _MAU_CO_DAU if co else _MAU_KHONG_DAU
    if not co:
        t = bo_dau(t)
    d = _ngay_so(t, hom_nay)
    if d:
        return d, d
    thu2 = hom_nay - timedelta(hom_nay.weekday())
    cn = thu2 + timedelta(6)
    m = mau["thu"].search(t)
    if m:
        ngay = thu2 + timedelta(_THU[m.group(1)] if m.group(1) else 6)
        if (m.group(3) and m.group(3) != ("này" if co else "nay")) or ngay < hom_nay:
            ngay += timedelta(7)
        return ngay, ngay
    if mau["cuoi_tuan_sau"].search(t):
        return cn + timedelta(6), cn + timedelta(7)
    if mau["cuoi_tuan"].search(t):
        return max(hom_nay, cn - timedelta(1)), cn
    if mau["tuan_sau"].search(t):
        return cn + timedelta(1), cn + timedelta(7)
    if mau["tuan_nay"].search(t):
        return hom_nay, cn
    for ten, cong in (("ngay_kia", 2), ("ngay_mai", 1), ("hom_nay", 0)):
        if mau[ten].search(t):
            return hom_nay + timedelta(cong), hom_nay + timedelta(cong)
    return None


def khoa_trong_cau(cau: str, ds_khoa: list[tuple[int, str]]) -> int | None:
    """= DocTuCau.khoa: id khoa duy nhất có tên trọn chữ trong câu (tên nằm trong tên dài hơn thì lấy tên dài)."""
    if not cau or not cau.strip():
        return None
    t = thuong(cau)
    co = co_dau(t)
    k = bo_dau(t)
    khop = [(i, bo_dau(thuong(ten))) for i, ten in ds_khoa
            if (chua_cum(t, thuong(ten)) if co else chua_cum(k, bo_dau(thuong(ten))))]
    con = [(i, a) for i, a in khop if not any(b != a and len(b) > len(a) and chua_cum(b, a) for _, b in khop)]
    return con[0][0] if len(con) == 1 else None
