"""Kiểm thử việc bàn giao model trong thư mục tạm, không chạy Docker."""
import hashlib
import json
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "scripts"))
import kiem_tra_mo_hinh as kt


class GoiMoHinh(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.dich = Path(tmp.name)
        self.file = self.dich / "goi.zip"
        self.model = self.dich / kt.GGUF
        self.model.write_bytes(b"cu")
        (self.dich / kt.META).write_bytes(b"thong tin cu")
        self.info = dict(file=kt.GGUF, mo_hinh_goc="Qwen/Qwen2.5-1.5B-Instruct", luong_tu="q4_k_m",
                         tham_so=dict(qlora=True), ket_qua=dict(dat=False),
                         sha256=hashlib.sha256(b"GGUFmoi").hexdigest())

    def goi(self, them=False):
        with zipfile.ZipFile(self.file, "w") as z:
            z.writestr(kt.GGUF, b"GGUFmoi")
            z.writestr(kt.META, json.dumps(self.info))
            if them:
                z.writestr("qwen-goc.gguf", b"khac")

    @patch.object(kt, "MIN_SIZE", 4)
    def test_kiem_tra_doc_rieng_va_sao_luu(self):
        self.goi()
        self.assertEqual(kt.kiem_tra(self.file), self.info)
        self.assertEqual(self.model.read_bytes(), b"cu")
        kt.nap(self.file, self.dich)
        self.assertEqual(self.model.read_bytes(), b"GGUFmoi")
        self.assertEqual((self.dich / (kt.GGUF + ".bak")).read_bytes(), b"cu")
        self.assertEqual((self.dich / (kt.META + ".bak")).read_bytes(), b"thong tin cu")

    @patch.object(kt, "MIN_SIZE", 4)
    def test_goi_loi_khong_ghi_de(self):
        self.goi(them=True)
        with self.assertRaisesRegex(ValueError, "đúng"):
            kt.nap(self.file, self.dich)
        self.info["sha256"] = "sai"
        self.goi()
        with self.assertRaisesRegex(ValueError, "SHA-256"):
            kt.nap(self.file, self.dich)
        self.assertEqual(self.model.read_bytes(), b"cu")
        self.assertEqual((self.dich / kt.META).read_bytes(), b"thong tin cu")
