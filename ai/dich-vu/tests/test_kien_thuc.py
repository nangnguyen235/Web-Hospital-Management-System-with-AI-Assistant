import pytest

from conftest import GOC_DU_AN
from kien_thuc import KhoKienThuc, cat_doan, doc_front_matter, doc_thu_muc

KIEN_THUC = GOC_DU_AN / "ai" / "kien-thuc"


def test_front_matter():
    meta, than = doc_front_matter("---\ntieu_de: A\npham_vi: BAC_SI\n---\n\n## Mục\nNội dung")
    assert meta == {"tieu_de": "A", "pham_vi": "BAC_SI"}
    assert than.startswith("## Mục")


def test_cat_doan_theo_tieu_de_va_do_dai():
    dai = "\n\n".join(["Câu dài " * 30] * 4)
    ds = cat_doan("t", f"## Một\nNgắn.\n\n## Hai\n{dai}", "CONG_KHAI", "Tài liệu")
    assert ds[0].tieu_de == "Một" and ds[0].noi_dung == "Ngắn."
    assert len([d for d in ds if d.tieu_de == "Hai"]) >= 2
    assert all(len(d.noi_dung) <= 800 for d in ds)


def test_doc_kho_that_du_ba_pham_vi():
    ds = doc_thu_muc(KIEN_THUC)
    assert {d.pham_vi for d in ds} == {"CONG_KHAI", "BAC_SI", "NOI_BO"}
    assert all(d.noi_dung for d in ds)


def test_pham_vi_sai_thi_bao_loi(tmp_path):
    (tmp_path / "x").mkdir()
    (tmp_path / "x" / "a.md").write_text("---\npham_vi: BI_MAT\n---\n## A\nb", encoding="utf-8")
    with pytest.raises(ValueError):
        doc_thu_muc(tmp_path)


def test_benh_nhan_khong_lay_duoc_doan_bac_si(nhung_gia):
    kho = KhoKienThuc(doc_thu_muc(KIEN_THUC), nhung_gia)
    cau = "bác sĩ ghi triệu chứng chẩn đoán ngày tái khám chỉ định xét nghiệm kê đơn thuốc trùng"
    kq_benh_nhan = kho.tim(cau, ["CONG_KHAI"], k=5)
    assert kq_benh_nhan and all(d.pham_vi == "CONG_KHAI" for d, _ in kq_benh_nhan)
    kq_bac_si = kho.tim(cau, ["CONG_KHAI", "BAC_SI"], k=5)
    assert any(d.pham_vi == "BAC_SI" for d, _ in kq_bac_si)
    assert all(d.pham_vi != "NOI_BO" for d, _ in kho.tim("đối soát giao dịch VNPAY IPN", ["CONG_KHAI", "BAC_SI"], k=10))


def test_tim_dung_doan(nhung_gia):
    kho = KhoKienThuc(doc_thu_muc(KIEN_THUC), nhung_gia)
    d, _ = kho.tim("phiếu chưa thanh toán giữ chỗ bao nhiêu phút", ["CONG_KHAI"], k=1)[0]
    assert "15 phút" in d.noi_dung
    assert kho.tim("abc", ["KHONG_CO"]) == []
