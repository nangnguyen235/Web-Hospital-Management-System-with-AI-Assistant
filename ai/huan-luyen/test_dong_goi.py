"""Các kiểm tra chạy ngoại tuyến, không phụ thuộc cache dữ liệu trên máy."""
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

import dong_goi
import du_lieu_ngoai


class InputKaggle(unittest.TestCase):
    def test_goi_chi_co_nguon_noi_bo(self):
        with tempfile.TemporaryDirectory() as tmp:
            file = dong_goi.dong_goi(Path(tmp) / "input.zip")
            with zipfile.ZipFile(file) as z:
                names = z.namelist()
                self.assertIsNone(z.testzip())
                self.assertEqual([x for x in names if x.endswith(".jsonl")], ["hoi-thoai-tu-viet.jsonl"])
                self.assertFalse(any(x.endswith((".csv", ".parquet", ".gguf", ".zip")) for x in names))
                self.assertIn("chuan_bi_du_lieu.py", names)
                self.assertEqual(len(json.loads(z.read("cong-cu.json"))), 6)
                for x in names:
                    self.assertEqual(Path(x).name, x)
                    if x.endswith(".py"):
                        compile(z.read(x), x, "exec")
                    if x.endswith(".md"):
                        self.assertIn("pham_vi: CONG_KHAI", z.read(x).decode())

    def test_input_chon_san(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            parquet = root / "train.parquet"
            parquet.touch()
            csv = root / du_lieu_ngoai.CSV
            with self.assertRaisesRegex(ValueError, "Add Input"):
                du_lieu_ngoai.nguon_tren_kaggle(root, str(parquet))
            csv.touch()
            self.assertEqual(du_lieu_ngoai.nguon_tren_kaggle(root, str(parquet)), (csv, parquet))
            with self.assertRaises(FileNotFoundError):
                du_lieu_ngoai.nguon_tren_kaggle(root, "missing.parquet")
            with patch.object(Path, "rglob", return_value=[csv]), patch.object(Path, "is_dir", return_value=False):
                with self.assertRaises(RuntimeError):
                    du_lieu_ngoai.nguon_tren_kaggle(root)

    def test_notebook(self):
        file = dong_goi.AI / "notebook/thehos_ai_kaggle.ipynb"
        nb = json.loads(file.read_text(encoding="utf-8"))
        for i, cell in enumerate(nb["cells"]):
            if cell["cell_type"] == "code":
                compile("".join(cell["source"]), f"cell-{i}", "exec")
