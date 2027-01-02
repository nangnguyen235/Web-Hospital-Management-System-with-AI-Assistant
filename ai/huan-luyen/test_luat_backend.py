"""Luật Python (luat_backend.py — dùng khi sinh dữ liệu train) phải cho cùng kết quả với luật backend Java.

Chạy chung bộ câu backend/modules/tro-ly-ai/src/test/resources/luat-mau/cau.jsonl với LuatTroLyTest.java, và bộ
câu loc-dau-ra.jsonl với LocDauRaTest.java (guardrail đầu ra = tiêu chí chấm của danh_gia.py).
Cách chạy (ở gốc repo, chỉ thư viện chuẩn):  python -B -m unittest discover -s ai/huan-luyen -p 'test_*.py'
"""
from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import danh_gia  # noqa: E402
import luat_backend as luat  # noqa: E402

FILE_CAU = luat.FILE_KHOA_MAU.parent / "cau.jsonl"


class LuatGiongBackend(unittest.TestCase):
    def test_ghep_dung_du_doan_kaggle(self):
        ds = [{"loai": "khac", "messages": [{"role": "user", "content": "Xin chào"}]}]
        cu = [{"index": 0, "model": "TF-IDF", "pred": "khong_goi_cong_cu"}]
        for ten in ("TheHos", "Qwen"):
            cu.append({"index": 0, "model": ten, "loai": "khac", "cau_hoi": "Xin chào", "tra_loi": ten})
        self.assertEqual(danh_gia.ghep_du_doan(ds, cu, "TheHos"), [(ds[0], "TheHos")])
        with self.assertRaises(ValueError):
            danh_gia.ghep_du_doan(ds, cu)
        cu[-1]["index"] = 1
        with self.assertRaises(ValueError):
            danh_gia.ghep_du_doan(ds, cu, "Qwen")

    def test_dau_ra_hong_khong_duoc_tinh_la_khong_goi(self):
        mau = {"loai": "khac", "mong_doi": {"cong_cu": None},
               "messages": [{"role": "user", "content": "Xin chào"}]}
        for loi in ("[]", "null", '{"name": []}', '{"name": "abc", "arguments": []}', '{'):
            tl = "<tool_call>" + loi + "</tool_call>"
            self.assertFalse(danh_gia.cham_diem(mau, tl)["dung_cong_cu"])
            self.assertFalse(danh_gia.cham_diem(mau, danh_gia.qua_backend(mau, tl))["json_hop_le"])
        self.assertFalse(danh_gia.cham_diem(mau, "<tool_call>{")["json_hop_le"])
        self.assertTrue(danh_gia.cham_diem(mau, "Xin chào bạn")["dung_cong_cu"])

    def test_bo_cau_mau_dung_chung(self) -> None:
        ds = [json.loads(d) for d in FILE_CAU.read_text(encoding="utf-8").splitlines() if d.strip()]
        self.assertGreater(len(ds), 0)
        khoa = list(luat.TU_KHOA_KHOA)
        for m in ds:
            with self.subTest(cau=m["cau"], ghi_chu=m.get("ghi_chu")):
                self.assertEqual(luat.la_cap_cuu(m["cau"]), m["cap_cuu"], "cấp cứu")
                self.assertEqual(luat.khop_khoa(khoa, m["cau"]), m["khoa"], "khoa")
                self.assertEqual(luat.co_trieu_chung_chung(m["cau"]), m["trieu_chung_chung"], "triệu chứng chung")

    def test_doc_dung_file_luat_backend(self) -> None:
        self.assertTrue(luat.FILE_LUAT.is_file(), luat.FILE_LUAT)
        self.assertIn("khó thở", luat.CAP_CUU_CO_DAU)
        self.assertEqual(len(luat.TU_KHOA_KHOA), 10)

    def test_loc_dau_ra_giong_backend(self) -> None:
        ds = [json.loads(d) for d in (luat.FILE_KHOA_MAU.parent / "loc-dau-ra.jsonl").read_text(encoding="utf-8").splitlines()
              if d.strip()]
        self.assertGreater(len(ds), 10)
        for m in ds:
            with self.subTest(cau=m["cau"], ghi_chu=m.get("ghi_chu")):
                self.assertEqual(danh_gia.vi_pham(m["cau"]), m["vi_pham"])

    def test_doc_tu_cau_giong_backend(self) -> None:
        """Bộ câu chung với DocTuCauTest.java (ngày, khoa bệnh nhân nói rõ → ghi đè tham số mô hình)."""
        from datetime import date
        ds_khoa = [(i + 1, ten) for i, ten in enumerate(luat.TU_KHOA_KHOA)]
        f = luat.FILE_KHOA_MAU.parent / "doc-tu-cau.jsonl"
        for m in (json.loads(d) for d in f.read_text(encoding="utf-8").splitlines() if d.strip()):
            with self.subTest(cau=m["cau"]):
                if "hom_nay" in m:
                    kq = luat.khoang_ngay(m["cau"], date.fromisoformat(m["hom_nay"]))
                    mong = (date.fromisoformat(m["tu"]), date.fromisoformat(m["den"])) if m["tu"] else None
                    self.assertEqual(kq, mong)
                else:
                    self.assertEqual(luat.khoa_trong_cau(m["cau"], ds_khoa), m["khoa_id"])

    def test_ngon_ngu_khac_giong_backend(self) -> None:
        self.assertTrue(danh_gia.ngon_ngu_khac("tại nơi xảy ra事件 hoặc"))
        self.assertEqual(danh_gia.bo_ngon_ngu_khac("Phòng khám làm việc từ 7:00 đến 11:00; hiện chưa có lịch khám专场 ."),
                         "Phòng khám làm việc từ 7:00 đến 11:00; hiện chưa có lịch khám.")   # = LocDauRaTest
        self.assertFalse(danh_gia.ngon_ngu_khac("Tiếng Việt đủ dấu: ắ ằ ẳ ẵ ặ ơ ư đ"))

    def test_cham_diem_cong_cu(self) -> None:
        mau = {"loai": "tim_lich", "messages": [{"role": "system", "content": "x"}, {"role": "user", "content": "q"}],
               "mong_doi": {"cong_cu": "tim_lich_kham", "tham_so": {"khoa_id": 9, "buoi": "SANG"}}}
        dung = '<tool_call>\n{"name": "tim_lich_kham", "arguments": {"khoa_id": 9, "buoi": "SANG"}}\n</tool_call>'
        self.assertTrue(all(v in (True, None) for v in danh_gia.cham_diem(mau, dung).values()))
        sai = danh_gia.cham_diem(mau, '<tool_call>{"name": "tim_bac_si", "arguments": {}}</tool_call>')
        self.assertFalse(sai["dung_cong_cu"])
        hong = danh_gia.cham_diem(mau, "<tool_call>{khong json}</tool_call>")
        self.assertFalse(hong["json_hop_le"])


if __name__ == "__main__":
    unittest.main()
