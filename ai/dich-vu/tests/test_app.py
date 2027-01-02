import json

import pytest
from fastapi.testclient import TestClient

import app as ung_dung
from conftest import GOC_DU_AN, BoSinhGia
from kien_thuc import KhoKienThuc, doc_thu_muc
from mo_hinh import MoHinhChat


@pytest.fixture
def khach(mau_qwen, nhung_gia):
    bo = BoSinhGia('<tool_call>\n{"name": "xem_thong_tin_cua_toi", "arguments": {"muc": "DON_THUOC"}}\n</tool_call>')
    ung_dung.TRANG_THAI.clear()
    ung_dung.TRANG_THAI.update(chat=MoHinhChat(bo, mau_qwen), ten="gia",
                               kho=KhoKienThuc(doc_thu_muc(GOC_DU_AN / "ai" / "kien-thuc"), nhung_gia))
    with TestClient(ung_dung.app) as c:
        yield c
    ung_dung.TRANG_THAI.clear()


def test_health(khach):
    r = khach.get("/health")
    assert r.status_code == 200
    assert r.json()["status"] == "UP"
    assert r.json()["so_doan"]["CONG_KHAI"] > 10


def test_chat_tra_dinh_dang_openai(khach):
    r = khach.post("/v1/chat/completions", json={"messages": [{"role": "user", "content": "Cho tôi xem đơn thuốc"}],
                                                 "tools": [], "max_tokens": 64})
    assert r.status_code == 200
    ch = r.json()["choices"][0]
    assert ch["finish_reason"] == "tool_calls"
    assert ch["message"]["content"] is None
    assert json.loads(ch["message"]["tool_calls"][0]["function"]["arguments"]) == {"muc": "DON_THUOC"}
    assert r.json()["usage"]["completion_tokens"] == 7


def test_chat_kiem_tham_so(khach):
    assert khach.post("/v1/chat/completions", json={"messages": []}).status_code == 422
    assert khach.post("/v1/chat/completions", json={"messages": [{"role": "user", "content": "a"}],
                                                    "max_tokens": 5000}).status_code == 422


def test_tim_kiem_theo_pham_vi(khach):
    r = khach.post("/v1/tim-kiem", json={"cau_hoi": "giờ khám buổi sáng", "pham_vi": ["CONG_KHAI"], "k": 2})
    assert r.status_code == 200
    kq = r.json()["ket_qua"]
    assert len(kq) == 2 and all(d["pham_vi"] == "CONG_KHAI" for d in kq)
    assert khach.post("/v1/tim-kiem", json={"cau_hoi": "a", "pham_vi": ["TAT_CA"]}).status_code == 400


def test_chat_qua_han_tra_504(khach):
    khoa = ung_dung.TRANG_THAI["chat"]._khoa
    khoa.acquire()  # mô hình đang bận với câu khác
    try:
        r = khach.post("/v1/chat/completions", json={"messages": [{"role": "user", "content": "a"}],
                                                     "thoi_gian_toi_da_s": 0.2})
    finally:
        khoa.release()
    assert r.status_code == 504
    assert khach.post("/v1/chat/completions", json={"messages": [{"role": "user", "content": "a"}],
                                                    "thoi_gian_toi_da_s": 0}).status_code == 422


def test_lam_nong_chi_dung_he_thong_va_cong_cu(mau_qwen, tmp_path):
    bo = BoSinhGia("Bỏ qua")
    chat = MoHinhChat(bo, mau_qwen)
    ung_dung.lam_nong(chat, tmp_path)
    assert bo.prompt_cuoi is None
    (tmp_path / "agent-he-thong.txt").write_text("Quy tắc chung", encoding="utf-8")
    (tmp_path / "cong-cu.json").write_text('[{"type":"function","function":{"name":"tim_lich_kham"}}]')
    ung_dung.lam_nong(chat, tmp_path)
    assert "Quy tắc chung" in bo.prompt_cuoi
    assert "tim_lich_kham" in bo.prompt_cuoi
    assert "<|im_start|>user" not in bo.prompt_cuoi
    assert bo.het_han_cuoi is not None
