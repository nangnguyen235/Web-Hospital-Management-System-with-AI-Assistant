import json

from conftest import BoSinhGia
from mo_hinh import MoHinhChat, chuan_hoa_tin_nhan, tach_cong_cu

CONG_CU = [{"type": "function", "function": {"name": "goi_y_khoa", "description": "Gợi ý khoa khám",
                                              "parameters": {"type": "object", "properties": {
                                                  "trieu_chung": {"type": "string"}}}}}]


def test_tach_mot_cong_cu():
    nd, goi = tach_cong_cu('<tool_call>\n{"name": "goi_y_khoa", "arguments": {"trieu_chung": "đau họng"}}\n</tool_call>')
    assert nd == ""
    assert goi[0]["type"] == "function"
    assert goi[0]["function"]["name"] == "goi_y_khoa"
    assert json.loads(goi[0]["function"]["arguments"]) == {"trieu_chung": "đau họng"}


def test_tach_nhieu_cong_cu_va_bo_khoi_hong():
    van_ban = ('Để tôi xem.\n<tool_call>{"name": "a", "arguments": "{\\"x\\": 1}"}</tool_call>'
               '<tool_call>{khong phai json}</tool_call><tool_call>{"arguments": {}}</tool_call>')
    nd, goi = tach_cong_cu(van_ban)
    assert nd == "Để tôi xem."
    assert [g["function"]["name"] for g in goi] == ["a"]
    assert json.loads(goi[0]["function"]["arguments"]) == {"x": 1}


def test_van_ban_thuong_khong_co_cong_cu():
    assert tach_cong_cu("Chào bạn, tôi giúp gì được?") == ("Chào bạn, tôi giúp gì được?", [])


def test_chuan_hoa_arguments_chuoi_thanh_dict():
    ds = chuan_hoa_tin_nhan([{"role": "assistant", "content": None, "tool_calls": [
        {"id": "c1", "type": "function", "function": {"name": "a", "arguments": '{"k": "v"}'}}]}])
    assert ds[0]["content"] == ""
    assert ds[0]["tool_calls"][0]["function"]["arguments"] == {"k": "v"}


def test_render_dung_dinh_dang_qwen(mau_qwen):
    bo = BoSinhGia("Bạn nên khám khoa Tai Mũi Họng.")
    mh = MoHinhChat(bo, mau_qwen)
    kq = mh.chat([
        {"role": "system", "content": "Bạn là trợ lý TheHos."},
        {"role": "user", "content": "Tôi đau họng"},
        {"role": "assistant", "content": None, "tool_calls": [
            {"id": "c1", "type": "function", "function": {"name": "goi_y_khoa", "arguments": '{"trieu_chung": "đau họng"}'}}]},
        {"role": "tool", "tool_call_id": "c1", "content": '{"khoa": "Tai Mũi Họng"}'},
    ], CONG_CU, 100, 0.1)
    p = bo.prompt_cuoi
    assert p.startswith("<|im_start|>system\nBạn là trợ lý TheHos.\n\n# Tools")
    assert '"description": "Gợi ý khoa khám"' in p  # tojson giữ chữ Việt như transformers
    # arguments là dict → không bị mã hóa JSON hai lần
    assert '<tool_call>\n{"name": "goi_y_khoa", "arguments": {"trieu_chung": "đau họng"}}\n</tool_call>' in p
    assert "<tool_response>\n{\"khoa\": \"Tai Mũi Họng\"}\n</tool_response>" in p
    assert p.endswith("<|im_start|>assistant\n")
    assert kq.noi_dung == "Bạn nên khám khoa Tai Mũi Họng."
    assert kq.goi_cong_cu == []
    assert kq.ly_do_dung == "stop"


def test_chat_tra_tool_calls(mau_qwen):
    bo = BoSinhGia('<tool_call>\n{"name": "goi_y_khoa", "arguments": {"trieu_chung": "ho"}}\n</tool_call>')
    kq = MoHinhChat(bo, mau_qwen).chat([{"role": "user", "content": "ho"}], CONG_CU, 50, 0.1)
    assert kq.ly_do_dung == "tool_calls"
    assert kq.goi_cong_cu[0]["function"]["name"] == "goi_y_khoa"


def test_qua_han_khi_cho_luot_thi_bo_khong_sinh(mau_qwen):
    """Request backend đã bỏ (quá 45 giây) không chiếm lượt sinh của tin đến sau (BR-23)."""
    import time

    import pytest
    from mo_hinh import HetGio

    bo = BoSinhGia("Chào bạn")
    mh = MoHinhChat(bo, mau_qwen)
    mh._khoa.acquire()  # một câu khác đang sinh
    try:
        with pytest.raises(HetGio):
            mh.chat([{"role": "user", "content": "ho"}], None, 50, 0.1, het_han=time.monotonic() + 0.2)
    finally:
        mh._khoa.release()
    assert bo.prompt_cuoi is None  # không gọi mô hình
    with pytest.raises(HetGio):
        mh.chat([{"role": "user", "content": "ho"}], None, 50, 0.1, het_han=time.monotonic() - 1)
    # Còn hạn: sinh bình thường và truyền hạn chót xuống bộ sinh (để dừng giữa chừng)
    han = time.monotonic() + 30
    assert mh.chat([{"role": "user", "content": "ho"}], None, 50, 0.1, het_han=han).noi_dung == "Chào bạn"
    assert bo.het_han_cuoi == han


def test_mo_hinh_ban_bo_som_truoc_han_chung(mau_qwen, monkeypatch):
    import time

    import pytest
    import mo_hinh

    monkeypatch.setattr(mo_hinh, "_GIAY_CHO_KHOA", 0.01)
    bo = BoSinhGia("Chào bạn")
    mh = MoHinhChat(bo, mau_qwen)
    with mh._khoa, pytest.raises(mo_hinh.HetGio, match="đang bận"):
        mh.chat([{"role": "user", "content": "ho"}], None, 50, 0.1, time.monotonic() + 30)
    assert bo.prompt_cuoi is None


def test_prompt_dai_chi_bo_luot_cu(mau_qwen, monkeypatch):
    import mo_hinh

    bo = BoSinhGia("Chào bạn")
    mh = MoHinhChat(bo, mau_qwen)
    khoi = [
        {"role": "system", "content": "Quy tắc TheHos"},
        {"role": "user", "content": "Câu cũ"},
        {"role": "assistant", "content": "Đáp án cũ"},
        {"role": "user", "content": "Câu hiện tại"},
        {"role": "tool", "content": "Tài liệu đúng của lượt này"},
    ]
    so_token_cu = bo.dem_token(mh.render(khoi, None))
    monkeypatch.setattr(mo_hinh, "_NGAN_SACH_PROMPT", so_token_cu - 1)
    mh.chat(khoi, None, 50, 0.1)
    assert "Câu cũ" not in bo.prompt_cuoi
    assert "Đáp án cũ" not in bo.prompt_cuoi
    assert all(t in bo.prompt_cuoi for t in ("Quy tắc TheHos", "Câu hiện tại", "Tài liệu đúng của lượt này"))
