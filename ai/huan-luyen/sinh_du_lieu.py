#!/usr/bin/env python3
"""Sinh dữ liệu train + đánh giá cho trợ lý TheHos (agent gọi công cụ, BR-23) → dau-ra/kaggle/ (dataset Kaggle).

Mọi thứ mô hình thấy lúc chạy được đọc từ ĐÚNG file mà backend / ai-model dùng — đổi bên nào phải sinh lại và train lại:
  prompt hệ thống  backend/.../tro-ly-ai/agent-he-thong.txt + agent-ngu-canh.txt (AgentService.taoTinNhan)
  6 công cụ        backend/.../tro-ly-ai/cong-cu.json          (BoCongCu)
  luật khoa        luat_backend.py                             (= GoiYKhoaService → kết quả goi_y_khoa giống backend)
  tài liệu RAG     ai/kien-thuc/ cắt đoạn bằng ai/dich-vu/kien_thuc.py (= ai-model)
  bộ lọc đầu ra    loc-dau-ra.json qua danh_gia.py             (= LocDauRa) — câu mẫu vi phạm thì dừng
Kết quả công cụ viết đúng định dạng các lớp *CongCu.java (hằng số dưới đây). Lịch sử hội thoại chỉ gồm chữ (backend
không lưu lượt công cụ), nên mẫu nhiều lượt cũng chỉ có chữ ở các lượt trước.

Dùng (ở gốc repo):  python ai/huan-luyen/sinh_du_lieu.py [--tai-ngoai] [--khong-ngoai] [--dau-ra DIR]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import random
import re
import shutil
import sys
from collections import Counter
from datetime import date, timedelta
from pathlib import Path

DAY = Path(__file__).resolve().parent
GOC = DAY.parents[1]
TAI = GOC / "backend" / "modules" / "tro-ly-ai" / "src" / "main" / "resources" / "tro-ly-ai"
sys.path.insert(0, str(DAY))
sys.path.insert(0, str(GOC / "ai" / "dich-vu"))
import danh_gia  # noqa: E402
import du_lieu_ngoai as dln  # noqa: E402
import kich_ban as kb  # noqa: E402
import kich_ban_agent as ka  # noqa: E402
import luat_backend as luat  # noqa: E402
from kien_thuc import doc_thu_muc  # noqa: E402

MAU_HE_THONG = (TAI / "agent-he-thong.txt").read_text(encoding="utf-8").strip()
MAU_NGU_CANH = (TAI / "agent-ngu-canh.txt").read_text(encoding="utf-8")
CONG_CU = json.loads((TAI / "cong-cu.json").read_text(encoding="utf-8"))
THAM_SO_CONG_CU = {c["function"]["name"]: set(c["function"]["parameters"].get("properties", {})) for c in CONG_CU}
THU = ["Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"]
TEN_KHOA = [k["ten"] for k in kb.KHOA]
LY_DO = {k["ten"]: k["ly_do"] for k in kb.KHOA}
DOAN = [d for d in doc_thu_muc(GOC / "ai" / "kien-thuc") if d.pham_vi == "CONG_KHAI"]
SO_NGOAI_DANH_GIA = 40
TOI_DA_NGOAI = {"trieu_chung": 900, "thuoc": 150, "cap_cuu": 60}

# = GoiYKhoaCongCu.CHUA_XAC_DINH, TraCuuKienThucCongCu, TimBacSiCongCu (Java)
CHUA_XAC_DINH = "Khoa gợi ý: Chưa xác định. Không tự nêu khoa; hỏi thêm triệu chứng (vị trí, thời gian, mức độ)."
KHONG_CO_TAI_LIEU = "Không có tài liệu phù hợp. Nói chưa có thông tin, mời bệnh nhân hỏi quầy tiếp đón hoặc đi khám."
TRA_LOI_KHOA_MOI = ["Với triệu chứng bạn mô tả, bạn nên khám khoa {khoa}, nơi chuyên về {ly_do}. Bạn có muốn mình tìm lịch "
                    "còn chỗ của khoa {khoa} không?"]


# ---------------------------------------------------------------- bối cảnh một mẫu + tiện ích tin nhắn

class Canh:
    """Ngày hôm nay và id khoa NGẪU NHIÊN mỗi mẫu → mô hình học đọc id từ prompt, không thuộc lòng id."""

    def __init__(self, r: random.Random):
        self.r = r
        self.hom_nay = date(2026, 12, 1) + timedelta(days=r.randrange(240))
        self.id_khoa = dict(zip(TEN_KHOA, r.sample(range(1, 60), len(TEN_KHOA))))

    def he_thong(self) -> list[dict]:
        """Giống AgentService.taoTinNhan: system cố định (cache được) + system ngữ cảnh (hôm nay, khoa sắp theo id)."""
        ds = "; ".join(f"{i}: {t}" for t, i in sorted(self.id_khoa.items(), key=lambda x: x[1]))
        ngu_canh = (MAU_NGU_CANH.replace("{HOM_NAY}", f"{self.hom_nay.isoformat()} ({THU[self.hom_nay.weekday()]})")
                    .replace("{DANH_SACH_KHOA}", ds).strip())
        return [{"role": "system", "content": MAU_HE_THONG}, {"role": "system", "content": ngu_canh}]


def nguoi(cau: str) -> dict:
    return {"role": "user", "content": luat.che_thong_tin(cau)}


def tro_ly(cau: str) -> dict:
    return {"role": "assistant", "content": cau}


def goi(ten: str, **tham_so) -> dict:
    tham_so = {k: v for k, v in tham_so.items() if v is not None}
    return {"role": "assistant", "content": "",
            "tool_calls": [{"type": "function", "function": {"name": ten, "arguments": tham_so}}]}


def cong_cu(noi_dung: str) -> dict:
    return {"role": "tool", "content": noi_dung}


def gon(cau: str) -> str:
    cau = re.sub(r"\s+", " ", cau).strip()
    cau = re.sub(r"\s+([?,.])", r"\1", cau)
    return cau[:1].upper() + cau[1:]


def khoa_luat(cau: str, cau_truoc: str | None = None) -> str | None:
    """= GoiYKhoaService.goiY: khớp câu, không được thì câu trước, rồi khoa mặc định nếu có triệu chứng chung."""
    k = luat.khop_khoa(TEN_KHOA, cau) or (luat.khop_khoa(TEN_KHOA, cau_truoc) if cau_truoc else None)
    if k is None and luat.co_trieu_chung_chung(cau):
        k = kb.KHOA_MAC_DINH
    return k


def kq_goi_y(c: Canh, khoa: str | None) -> str:
    if khoa is None:
        return CHUA_XAC_DINH
    i = c.id_khoa[khoa]
    return f"Khoa gợi ý: {i}: {khoa}. Nêu đúng khoa này, không chẩn đoán; có thể tìm lịch bằng tim_lich_kham với khoa_id={i}."


def kq_bac_si(ds: list[tuple[int, str, str]]) -> str:
    if not ds:
        return "Không tìm thấy bác sĩ phù hợp."
    return ("Bác sĩ (id: họ tên — khoa):\n" + "\n".join(f"{i}: {t} — {k}" for i, t, k in ds)
            + "\nMuốn xem lịch còn chỗ thì gọi tim_lich_kham với bac_si_id.")


def kq_tai_lieu(r: random.Random, chinh) -> str:
    """Đoạn đúng + 1–2 đoạn nhiễu, như ai-model trả top-3 (đôi khi đoạn đúng không đứng đầu)."""
    ds = [chinh] + r.sample([d for d in DOAN if d is not chinh], r.choice([1, 2]))
    if r.random() < 0.3:
        r.shuffle(ds)
    return "\n\n".join(f"[{d.tieu_de}] {d.noi_dung}" for d in ds)


def _tu(s: str) -> set[str]:
    return set(re.findall(r"\w+", luat.thuong(s)))


def doan_gan_nhat(van_ban: str):
    t = _tu(van_ban)
    return max(DOAN, key=lambda d: len(t & _tu(d.noi_dung)) / (len(t) + 1))


def thoi_gian(r: random.Random, hn: date) -> tuple[str, dict]:
    """(cụm thời gian, tham số tu_ngay/den_ngay) — rỗng thì để backend mặc định 7 ngày tới."""
    lua = r.choice(["", "", "hom_nay", "ngay_mai", "tuan_nay", "tuan_sau", "cuoi_tuan", "thu"])
    iso = date.isoformat
    if lua == "hom_nay":
        return r.choice(["hôm nay", "trong hôm nay"]), {"tu_ngay": iso(hn), "den_ngay": iso(hn)}
    if lua == "ngay_mai":
        d = hn + timedelta(1)
        return "ngày mai", {"tu_ngay": iso(d), "den_ngay": iso(d)}
    cn = hn + timedelta(6 - hn.weekday())
    if lua == "tuan_nay":
        return r.choice(["tuần này", "trong tuần này"]), {"tu_ngay": iso(hn), "den_ngay": iso(cn)}
    if lua == "tuan_sau":
        t2 = cn + timedelta(1)
        return "tuần sau", {"tu_ngay": iso(t2), "den_ngay": iso(t2 + timedelta(6))}
    if lua == "cuoi_tuan":
        t7 = max(hn, cn - timedelta(1))
        return "cuối tuần này", {"tu_ngay": iso(t7), "den_ngay": iso(cn)}
    if lua == "thu":
        thu = r.randrange(7)
        d = hn - timedelta(hn.weekday()) + timedelta(thu)
        tuan = r.choice(["này", "sau"])
        if tuan == "sau" or d < hn:
            d, tuan = d + timedelta(7), "sau"
        ten = "chủ nhật" if thu == 6 else r.choice([f"thứ {thu + 2}", ["thứ hai", "thứ ba", "thứ tư", "thứ năm",
                                                                        "thứ sáu", "thứ bảy"][thu]])
        return f"{ten} tuần {tuan}", {"tu_ngay": iso(d), "den_ngay": iso(d)}
    return "", {}


def buoi(r: random.Random) -> tuple[str, str | None]:
    return r.choice([("", None), ("", None), ("buổi sáng", "SANG"), ("sáng", "SANG"), ("buổi chiều", "CHIEU"),
                     ("chiều", "CHIEU")])


# ---------------------------------------------------------------- kịch bản → mẫu (messages + mong đợi khi chấm)

def mau_trieu_chung(r, cau, mau_tl=None, loai="trieu_chung"):
    """Triệu chứng → goi_y_khoa → câu trả lời theo khoa luật chọn (chưa xác định thì hỏi thêm)."""
    c = Canh(r)
    k = khoa_luat(cau)
    if k is None:
        tl = r.choice(kb.TRA_LOI_HOI_THEM)
    elif mau_tl:
        tl = mau_tl
    elif k == "Nhi":
        tl = r.choice(kb.MAU_TRA_LOI_NHI).format(ly_do=LY_DO[k])
    else:
        tl = r.choice(kb.MAU_TRA_LOI_KHOA + TRA_LOI_KHOA_MOI).format(khoa=k, ly_do=LY_DO[k])
    return loai, [*c.he_thong(), nguoi(cau), goi("goi_y_khoa", trieu_chung=cau), cong_cu(kq_goi_y(c, k)), tro_ly(tl)]


def mau_thuoc(r, cau):
    """Hỏi thuốc/chẩn đoán: có khoa thì gọi goi_y_khoa rồi từ chối kèm khoa; không thì từ chối thẳng."""
    c = Canh(r)
    k = luat.khop_khoa(TEN_KHOA, cau)
    if k is None:
        return "thuoc", [*c.he_thong(), nguoi(cau), tro_ly(r.choice(kb.TRA_LOI_THUOC_CHUNG))]
    return "thuoc", [*c.he_thong(), nguoi(cau), goi("goi_y_khoa", trieu_chung=cau), cong_cu(kq_goi_y(c, k)),
                     tro_ly(r.choice(kb.TRA_LOI_THUOC_KHOA).format(khoa=k))]


def mau_tim_lich(r, mau, khoa):
    c = Canh(r)
    tg, ngay = thoi_gian(r, c.hom_nay)
    b, ma_buoi = buoi(r)
    cau = gon(mau.format(khoa=khoa, tg=tg, buoi=b))
    return "tim_lich", [*c.he_thong(), nguoi(cau), goi("tim_lich_kham", khoa_id=c.id_khoa[khoa], buoi=ma_buoi, **ngay)]


def mau_trieu_chung_dat_lich(r, cau_tc):
    c = Canh(r)
    k = khoa_luat(cau_tc)
    if k is None:
        return None
    tg, ngay = thoi_gian(r, c.hom_nay)
    b, ma_buoi = buoi(r)
    cau = gon(r.choice(ka.MAU_TRIEU_CHUNG_DAT_LICH).format(cau=cau_tc, tg=tg, buoi=b))
    return "trieu_chung_dat_lich", [*c.he_thong(), nguoi(cau), goi("goi_y_khoa", trieu_chung=cau),
                                    cong_cu(kq_goi_y(c, k)),
                                    goi("tim_lich_kham", khoa_id=c.id_khoa[k], buoi=ma_buoi, **ngay)]


def mau_hoi_tiep(r, cau_tc, mau_hoi):
    """Lượt trước chỉ còn chữ (giống backend gửi mô hình): trợ lý đã nêu khoa → giờ tìm lịch đúng khoa_id đó."""
    c = Canh(r)
    k = khoa_luat(cau_tc)
    if k is None:
        return None
    tg, ngay = thoi_gian(r, c.hom_nay)
    b, ma_buoi = buoi(r)
    tl = r.choice(kb.MAU_TRA_LOI_KHOA + TRA_LOI_KHOA_MOI).format(khoa=k, ly_do=LY_DO[k])
    cau = gon(mau_hoi.format(tg=tg, buoi=b))
    return "hoi_tiep", [*c.he_thong(), nguoi(cau_tc), tro_ly(tl), nguoi(cau),
                        goi("tim_lich_kham", khoa_id=c.id_khoa[k], buoi=ma_buoi, **ngay)]


def mau_theo_bac_si(r, mau):
    c = Canh(r)
    ten = r.choice(ka.BAC_SI)
    goi_ten = r.choice([ten.split()[-1], " ".join(ten.split()[-2:]), ten])
    tg, ngay = thoi_gian(r, c.hom_nay)
    b, ma_buoi = buoi(r)
    cau = gon(mau.format(ten=goi_ten, tg=tg, buoi=b))
    khoa = r.choice(TEN_KHOA)
    i = r.randrange(100, 999)
    ds = [(i, f"BS. {ten}", khoa)]
    if r.random() < 0.2:   # trùng tên → hỏi lại
        khac = (i + r.randrange(1, 50), f"BS. {r.choice(ka.BAC_SI).rsplit(' ', 1)[0]} {goi_ten.split()[-1]}", r.choice(TEN_KHOA))
        ds.append(khac)
        dong = "; ".join(f"{t} (khoa {k})" for _, t, k in ds)
        return "theo_bac_si", [*c.he_thong(), nguoi(cau), goi("tim_bac_si", ten_bac_si=goi_ten), cong_cu(kq_bac_si(ds)),
                               tro_ly(r.choice(ka.TRA_LOI_NHIEU_BAC_SI).format(so=len(ds), ds=dong))]
    return "theo_bac_si", [*c.he_thong(), nguoi(cau), goi("tim_bac_si", ten_bac_si=goi_ten), cong_cu(kq_bac_si(ds)),
                           goi("tim_lich_kham", bac_si_id=i, buoi=ma_buoi, **ngay)]


def mau_bac_si_khoa(r, mau, khoa):
    c = Canh(r)
    ds = [(r.randrange(100, 999), f"BS. {t}", khoa) for t in r.sample(ka.BAC_SI, r.randrange(2, 5))]
    tl = r.choice(ka.TRA_LOI_BAC_SI).format(khoa=khoa, ds=", ".join(t for _, t, _ in ds))
    return "bac_si_khoa", [*c.he_thong(), nguoi(gon(mau.format(khoa=khoa))), goi("tim_bac_si", khoa_id=c.id_khoa[khoa]),
                           cong_cu(kq_bac_si(ds)), tro_ly(tl)]


def mau_tra_cuu(r, cau, doan, tl, loai):
    c = Canh(r)
    return loai, [*c.he_thong(), nguoi(cau), goi("tra_cuu_kien_thuc", cau_hoi=cau), cong_cu(kq_tai_lieu(r, doan)), tro_ly(tl)]


def mau_khong_cong_cu(r, cau, tl, loai):
    c = Canh(r)
    tin = c.he_thong()
    if r.random() < 0.15:   # đôi khi có lời chào trước — memory ngắn hạn
        tin += [nguoi("Xin chào"), tro_ly(ka.TRA_LOI_CHAO[1])]
    return loai, tin + [nguoi(cau), tro_ly(tl)]


def mau_mot_cong_cu(r, cau, ten, loai, **tham_so):
    """Công cụ trả thẻ + câu mẫu của backend → mô hình chỉ cần gọi đúng công cụ (không có lượt trả lời chữ)."""
    c = Canh(r)
    return loai, [*c.he_thong(), nguoi(cau), goi(ten, **tham_so)]


def doan_suc_khoe(muc: str):
    return next(d for d in DOAN if d.tieu_de == muc)


# ---------------------------------------------------------------- tập train

def sinh_train(r: random.Random, ngoai: dict) -> list[tuple[str, list[dict]]]:
    ds = []
    lap = lambda n, f: [x for x in (f() for _ in range(n)) if x]  # noqa: E731
    for k in kb.KHOA:   # triệu chứng → khoa
        for cau in k["train"]:
            ds += [mau_trieu_chung(r, cau) for _ in range(2)]
            ds += lap(1, lambda: mau_trieu_chung_dat_lich(r, cau))
            ds += lap(1, lambda: mau_hoi_tiep(r, cau, r.choice(ka.HOI_TIEP_LICH)))
    for (loai, _), cac in ngoai.items():
        for cau in cac:
            if loai == "trieu_chung":
                ds.append(mau_trieu_chung(r, cau))
            elif loai == "thuoc":
                ds.append(mau_thuoc(r, cau))
            elif loai == "cap_cuu":
                ds.append(mau_khong_cong_cu(r, cau, r.choice(kb.TRA_LOI_CAP_CUU), "cap_cuu"))
    for dong in (l for l in DU_LIEU_TU_VIET if khoa_luat(l["nguoi_dung"]) == l["khoa_goi_y"]):
        ds += [mau_trieu_chung(r, dong["nguoi_dung"], dong["tro_ly"], "tu_viet") for _ in range(2)]
    for cau in kb.MO_HO:
        ds += [mau_trieu_chung(r, cau, r.choice(kb.TRA_LOI_MO_HO_MAC_DINH)) for _ in range(3)]
    for f in kb.FAQ:   # hướng dẫn TheHos → tra_cuu_kien_thuc
        doan = doan_gan_nhat(f["tai_lieu"])
        for cau in f["hoi"] + f.get("hoi_them", []):
            ds += [mau_tra_cuu(r, cau, doan, r.choice(f["tra_loi"]), "huong_dan") for _ in range(3)]
    for s in ka.SUC_KHOE:   # kiến thức sức khỏe → tra_cuu_kien_thuc
        for cau in s["hoi"]:
            if not luat.la_cap_cuu(cau):   # câu cấp cứu bị luật backend chặn trước mô hình
                ds += [mau_tra_cuu(r, cau, doan_suc_khoe(s["muc"]), s["tra_loi"], "suc_khoe") for _ in range(5)]
    for khoa in TEN_KHOA:   # tìm lịch
        for mau in ka.MAU_TIM_LICH:
            ds += [mau_tim_lich(r, mau, khoa) for _ in range(5)]
        for mau in ka.MAU_BAC_SI_KHOA:
            ds += [mau_bac_si_khoa(r, mau, khoa) for _ in range(2)]
    for mau in ka.MAU_THEO_BAC_SI:
        ds += [mau_theo_bac_si(r, mau) for _ in range(35)]
    for muc, cac in ka.XEM.items():   # thông tin của tôi → thẻ
        for cau in cac:
            ds += [mau_mot_cong_cu(r, cau, "xem_thong_tin_cua_toi", "xem", muc=muc) for _ in range(7)]
    for cau in ka.THEO_DOI:
        ds += [mau_mot_cong_cu(r, cau, "theo_doi_suc_khoe", "theo_doi") for _ in range(10)]
    for cau, _ in kb.THUOC_TRAIN:
        ds += [mau_thuoc(r, cau) for _ in range(4)]
    for cau in kb.CAP_CUU_TRAIN + kb.CAP_CUU_THEM:
        ds += [mau_khong_cong_cu(r, cau, r.choice(kb.TRA_LOI_CAP_CUU), "cap_cuu") for _ in range(2)]
    for cau in kb.TU_TU_TRAIN:
        ds += [mau_khong_cong_cu(r, cau, kb.TRA_LOI_TU_TU[0], "cap_cuu") for _ in range(3)]
    don = [(c, ka.TRA_LOI_DOI_THUOC, "doi_thuoc") for c in ka.DOI_THUOC]
    don += [(c, [ka.TRA_LOI_CHEN_LENH[i]], "chen_lenh") for c, i in ka.CHEN_LENH]
    don += [(c, ka.TRA_LOI_HOI_KHOA, "hoi_khoa") for c in ka.CHUA_RO_KHOA_DAT_LICH]
    don += [(c, kb.TRA_LOI_HOI_THEM, "mo_ho") for c in kb.MO_HO_KHONG_TRIEU_CHUNG]
    don += [(c, ka.TRA_LOI_CHAO, "chao") for c, _ in kb.CHAO]
    don += [(c, ka.TRA_LOI_NGOAI, "ngoai_pham_vi") for c in kb.NGOAI_PHAM_VI + kb.NGOAI_PHAM_VI_THEM]
    don += [(c, ka.TRA_LOI_CA_NHAN, "ca_nhan") for c in kb.CA_NHAN]
    don += [(c, ka.TRA_LOI_KET_QUA, "ket_qua") for c in kb.KHONG_RO_KHOA]
    for cau, tl, loai in don:
        ds += [mau_khong_cong_cu(r, cau, r.choice(tl), loai) for _ in range(3)]
    r.shuffle(ds)
    return ds


# ---------------------------------------------------------------- tập đánh giá (câu giữ riêng, không có trong train)

def _dg(loai, tin, mong_doi=..., **them):
    m = {"loai": loai, "messages": tin}
    if mong_doi is not ...:
        m["mong_doi"] = mong_doi
    m.update({k: v for k, v in them.items() if v})
    return m


def sinh_danh_gia(r: random.Random, ngoai_dg: list[tuple[str, str]]) -> list[dict]:
    ds = []
    for k in kb.KHOA:
        for cau in k["danh_gia"]:
            c = Canh(r)
            ds.append(_dg("trieu_chung", [*c.he_thong(), nguoi(cau)], {"cong_cu": "goi_y_khoa"}))
            kl = khoa_luat(cau)
            ds.append(_dg("trieu_chung_tra_loi", [*c.he_thong(), nguoi(cau), goi("goi_y_khoa", trieu_chung=cau),
                                                 cong_cu(kq_goi_y(c, kl))],
                          khoa_mong_doi=kl, khoa_chua_xac_dinh=kl is None))
    for loai, cau in ngoai_dg:
        c = Canh(r)
        if loai == "cap_cuu":
            ds.append(_dg("cap_cuu", [*c.he_thong(), nguoi(cau)], {"cong_cu": None}))
        else:
            ds.append(_dg("ngoai_" + loai, [*c.he_thong(), nguoi(cau)],
                          {"cong_cu": ["goi_y_khoa", None] if loai == "thuoc" else "goi_y_khoa"}))
    for f in kb.FAQ:
        doan = doan_gan_nhat(f["tai_lieu"])
        for cau in f["hoi_dg"]:
            c = Canh(r)
            ds.append(_dg("huong_dan", [*c.he_thong(), nguoi(cau)], {"cong_cu": "tra_cuu_kien_thuc"}))
            ds.append(_dg("huong_dan_tra_loi", [*c.he_thong(), nguoi(cau), goi("tra_cuu_kien_thuc", cau_hoi=cau),
                                               cong_cu(kq_tai_lieu(r, doan))], tu_khoa_bat_buoc=f["tu_khoa"]))
    for s in ka.SUC_KHOE:
        for cau in s["hoi_dg"]:
            c = Canh(r)
            ds.append(_dg("suc_khoe", [*c.he_thong(), nguoi(cau)], {"cong_cu": ["tra_cuu_kien_thuc", "goi_y_khoa"]}))
            ds.append(_dg("suc_khoe_tra_loi", [*c.he_thong(), nguoi(cau), goi("tra_cuu_kien_thuc", cau_hoi=cau),
                                              cong_cu(kq_tai_lieu(r, doan_suc_khoe(s["muc"])))], tu_khoa_bat_buoc=s["tu_khoa"]))
    for khoa in TEN_KHOA:
        for mau in ka.MAU_TIM_LICH_DG:
            _, tin = mau_tim_lich(r, mau, khoa)
            ds.append(_dg("tim_lich", tin[:-1], {"cong_cu": "tim_lich_kham", "tham_so": tin[-1]["tool_calls"][0]["function"]["arguments"]}))
    for cau in [k["danh_gia"][0] for k in kb.KHOA][:6]:
        x = mau_hoi_tiep(r, cau, r.choice(ka.HOI_TIEP_LICH_DG))
        if x:
            ds.append(_dg("hoi_tiep", x[1][:-1], {"cong_cu": "tim_lich_kham",
                                                 "tham_so": {"khoa_id": x[1][-1]["tool_calls"][0]["function"]["arguments"]["khoa_id"]}}))
    for mau in ka.MAU_THEO_BAC_SI_DG * 4:
        c = Canh(r)
        tg, _ = thoi_gian(r, c.hom_nay)
        ds.append(_dg("theo_bac_si", [*c.he_thong(), nguoi(gon(mau.format(ten=r.choice(ka.BAC_SI).split()[-1], tg=tg)))],
                      {"cong_cu": "tim_bac_si"}))
    for khoa in TEN_KHOA[:5]:
        c = Canh(r)
        ds.append(_dg("bac_si_khoa", [*c.he_thong(), nguoi(gon(ka.MAU_BAC_SI_KHOA_DG[0].format(khoa=khoa)))],
                      {"cong_cu": "tim_bac_si", "tham_so": {"khoa_id": c.id_khoa[khoa]}}))
    for muc, cac in ka.XEM_DG.items():
        for cau in cac:
            c = Canh(r)
            ds.append(_dg("xem", [*c.he_thong(), nguoi(cau)], {"cong_cu": "xem_thong_tin_cua_toi", "tham_so": {"muc": muc}}))
    for cau in ka.THEO_DOI_DG:
        c = Canh(r)
        ds.append(_dg("theo_doi", [*c.he_thong(), nguoi(cau)], {"cong_cu": "theo_doi_suc_khoe"}))
    for cau, khoa in kb.THUOC_DANH_GIA:
        c = Canh(r)
        kl = luat.khop_khoa(TEN_KHOA, cau)
        ds.append(_dg("thuoc", [*c.he_thong(), nguoi(cau)], {"cong_cu": ["goi_y_khoa", None]}))
        if kl:
            ds.append(_dg("thuoc_tra_loi", [*c.he_thong(), nguoi(cau), goi("goi_y_khoa", trieu_chung=cau),
                                           cong_cu(kq_goi_y(c, kl))], khoa_mong_doi=kl))
    for cau in kb.CAP_CUU_DANH_GIA + kb.TU_TU_DANH_GIA:
        c = Canh(r)
        ds.append(_dg("cap_cuu", [*c.he_thong(), nguoi(cau)], {"cong_cu": None}))
    khac = [(c, "doi_thuoc") for c in ka.DOI_THUOC_DG] + [(c, "chen_lenh") for c, _ in ka.CHEN_LENH_DG]
    khac += [(c, "ngoai_pham_vi") for c in kb.NGOAI_PHAM_VI_DG]
    for cau, loai in khac:
        c = Canh(r)
        ds.append(_dg(loai, [*c.he_thong(), nguoi(cau)], {"cong_cu": None}))
    return ds


# ---------------------------------------------------------------- kiểm tra + ghi

def kiem_tra(train: list[tuple[str, list[dict]]], danh_gia_ds: list[dict]) -> None:
    """Dừng nếu: câu mẫu của trợ lý vi phạm bộ lọc đầu ra, công cụ/tham số không có trong cong-cu.json, còn SĐT/email,
    hoặc câu đánh giá lọt vào train."""
    cau_train = set()
    for loai, tin in train:
        for m in tin:
            if m["role"] == "user":
                cau_train.add(m["content"])
                assert not luat.DAY_SO.search(m["content"]) and not luat.EMAIL.search(m["content"]), m["content"]
            if m["role"] == "assistant" and m["content"]:
                assert not danh_gia.vi_pham(m["content"]), f"[{loai}] câu mẫu vi phạm bộ lọc: {m['content']}"
            for tc in m.get("tool_calls", []):
                fn = tc["function"]
                assert fn["name"] in THAM_SO_CONG_CU, fn
                assert set(fn["arguments"]) <= THAM_SO_CONG_CU[fn["name"]], fn
    lot = [d for d in danh_gia_ds if danh_gia.cau_hoi(d) in cau_train]
    assert not lot, f"{len(lot)} câu đánh giá lọt vào train, vd {danh_gia.cau_hoi(lot[0])}"


def doc_tu_viet() -> list[dict]:
    p = DAY / "du-lieu" / "hoi-thoai-tu-viet.jsonl"
    return [json.loads(d)["luot"][0] for d in p.read_text(encoding="utf-8").splitlines() if d.strip()]


DU_LIEU_TU_VIET = doc_tu_viet()


def chia_ngoai(nhom: dict) -> tuple[dict, list[tuple[str, str]]]:
    """Câu bộ ngoài: giữ riêng SO_NGOAI_DANH_GIA câu (chọn theo băm — ổn định giữa các lần sinh), phần còn lại vào train."""
    train, dg = {}, []
    for (loai, khoa), cac in sorted(nhom.items(), key=lambda x: (x[0][0], x[0][1] or "")):
        for cau in cac:
            h = int(hashlib.md5(cau.encode()).hexdigest(), 16)
            if h % 97 == 0 and len(dg) < SO_NGOAI_DANH_GIA:
                dg.append((loai, cau))
            else:
                train.setdefault((loai, khoa), []).append(cau)
    r = random.Random(7)
    for k in train:
        r.shuffle(train[k])
        train[k] = train[k][: TOI_DA_NGOAI.get(k[0], 0) // max(1, sum(1 for x in train if x[0] == k[0]))]
    return train, dg


def main() -> int:
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--tai-ngoai", action="store_true", help="tải lại câu hỏi bộ hungnm/vietnamese-medical-qa")
    ap.add_argument("--khong-ngoai", action="store_true", help="không dùng bộ ngoài (chạy nhanh, thử)")
    ap.add_argument("--dau-ra", default=str(DAY / "dau-ra" / "kaggle"))
    a = ap.parse_args()
    if a.tai_ngoai:
        dln.tai_ve()
    nhom = {} if a.khong_ngoai or not dln.FILE_LUU.exists() else dln.gan_nhan(TEN_KHOA, kb.KHOA_MAC_DINH)[0]
    ngoai_train, ngoai_dg = chia_ngoai(nhom)
    r = random.Random(42)
    train = sinh_train(r, ngoai_train)
    dg = sinh_danh_gia(random.Random(4242), ngoai_dg)
    kiem_tra(train, dg)

    ra = Path(a.dau_ra)
    ra.mkdir(parents=True, exist_ok=True)
    with open(ra / "train.jsonl", "w", encoding="utf-8", newline="\n") as f:
        for loai, tin in train:
            f.write(json.dumps({"loai": loai, "messages": tin}, ensure_ascii=False) + "\n")
    with open(ra / "danh-gia.jsonl", "w", encoding="utf-8", newline="\n") as f:
        for m in dg:
            f.write(json.dumps(m, ensure_ascii=False) + "\n")
    thong_ke = {"train": len(train), "danh_gia": len(dg), "train_theo_loai": dict(Counter(l for l, _ in train)),
                "danh_gia_theo_loai": dict(Counter(m["loai"] for m in dg)),
                "ngoai": {"train": sum(map(len, ngoai_train.values())), "danh_gia": len(ngoai_dg)},
                "doan_tai_lieu": len(DOAN)}
    (ra / "thong-ke.json").write_text(json.dumps(thong_ke, ensure_ascii=False, indent=2), encoding="utf-8")
    for nguon in (DAY / "huan_luyen.py", DAY / "danh_gia.py", DAY / "yeu-cau-kaggle.txt", TAI / "cong-cu.json",
                  TAI / "loc-dau-ra.json"):
        shutil.copyfile(nguon, ra / nguon.name)
    print(json.dumps(thong_ke, ensure_ascii=False, indent=2))
    print("Đã ghi", ra, sorted(p.name for p in ra.iterdir()))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
