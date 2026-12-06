import hashlib
import re
import sys
from pathlib import Path

import numpy as np
import pytest

THU_MUC = Path(__file__).resolve().parent
sys.path.insert(0, str(THU_MUC.parent))
GOC_DU_AN = THU_MUC.parents[2]


class NhungGia:
    """Embedding giả: túi từ băm vào 256 chiều, chuẩn hóa L2 — đủ để câu trùng từ đứng gần nhau."""

    def ma_hoa(self, van_ban):
        kq = np.zeros((len(van_ban), 256), dtype=np.float32)
        for i, vb in enumerate(van_ban):
            for tu in re.findall(r"\w+", vb.lower().replace("query:", "").replace("passage:", "")):
                kq[i, int(hashlib.md5(tu.encode()).hexdigest(), 16) % 256] += 1
        return kq / np.clip(np.linalg.norm(kq, axis=1, keepdims=True), 1e-9, None)


class BoSinhGia:
    def __init__(self, tra_ve: str):
        self.tra_ve = tra_ve
        self.prompt_cuoi = None

    def dem_token(self, prompt):
        return len(prompt) // 4

    def sinh(self, prompt, max_tokens, temperature, het_han=None):
        self.prompt_cuoi = prompt
        self.het_han_cuoi = het_han
        return self.tra_ve, 7


@pytest.fixture
def mau_qwen():
    return (THU_MUC / "qwen25_chat_template.jinja").read_text(encoding="utf-8")


@pytest.fixture
def nhung_gia():
    return NhungGia()
