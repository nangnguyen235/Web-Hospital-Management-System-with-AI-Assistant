"""Kiểm tra gói TheHos từ Kaggle. Mặc định chỉ đọc, không khởi động Docker."""
import argparse
import hashlib
import json
import os
import tempfile
import zipfile
from contextlib import nullcontext
from pathlib import Path

GGUF = "thehos-agent-q4_k_m.gguf"
META = "thong-tin.json"
MIN_SIZE = 500_000_000
MAX_SIZE = 2_000_000_000


def kiem_tra(goi, tam=None):
    with zipfile.ZipFile(goi) as z:
        if sorted(z.namelist()) != sorted([GGUF, META]):
            raise ValueError(f"Gói phải chứa đúng {GGUF} và {META} ở thư mục gốc")
        if z.getinfo(META).file_size > 2_000_000 or not MIN_SIZE <= z.getinfo(GGUF).file_size <= MAX_SIZE:
            raise ValueError("Kích thước tệp bất thường")
        raw = z.read(META)
        info = json.loads(raw)
        if (not isinstance(info, dict) or info.get("file") != GGUF or info.get("luong_tu") != "q4_k_m"
                or info.get("mo_hinh_goc") != "Qwen/Qwen2.5-1.5B-Instruct"
                or not isinstance(info.get("tham_so"), dict) or info["tham_so"].get("qlora") is not True
                or not isinstance(info.get("ket_qua"), dict)):
            raise ValueError("Sai thông tin mô hình TheHos QLoRA Q4_K_M")
        sha = hashlib.sha256()
        with z.open(GGUF) as src, ((tam / GGUF).open("wb") if tam else nullcontext()) as dst:
            if src.read(4) != b"GGUF":
                raise ValueError("Sai định dạng GGUF")
            sha.update(b"GGUF")
            if dst:
                dst.write(b"GGUF")
            for block in iter(lambda: src.read(1024 * 1024), b""):
                sha.update(block)
                if dst:
                    dst.write(block)
        if sha.hexdigest() != info.get("sha256"):
            raise ValueError("Thiếu hoặc sai SHA-256 của GGUF")
        if tam:
            (tam / META).write_bytes(raw)
        return info


def nap(goi, dich):
    dich.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=dich) as tmp:
        tam = Path(tmp)
        info = kiem_tra(goi, tam)
        # Hard link trong cùng ổ để giữ lại bản cũ mà không sao chép thêm 1 GB.
        co_meta = (dich / META).exists()
        for name in (GGUF, META):
            cu = dich / name
            if cu.exists():
                os.link(cu, tam / (name + ".bak"))
                (tam / (name + ".bak")).replace(dich / (name + ".bak"))
        (tam / META).replace(dich / META)
        try:
            (tam / GGUF).replace(dich / GGUF)
        except OSError:
            backup = dich / (META + ".bak")
            if co_meta:
                backup.replace(dich / META)
            else:
                (dich / META).unlink()
            raise
        return info


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("goi", type=Path)
    parser.add_argument("--nap", type=Path, help="Thư mục đích. Bỏ qua để chỉ kiểm tra")
    args = parser.parse_args()
    try:
        info = nap(args.goi, args.nap) if args.nap else kiem_tra(args.goi)
    except (OSError, ValueError, zipfile.BadZipFile, RuntimeError) as exc:
        parser.error(str(exc))
    print("Đúng gói TheHos, SHA-256 khớp", info["sha256"])
    print("Kết quả FP16 trên Kaggle", "ĐẠT" if info["ket_qua"].get("dat") is True else "CHƯA ĐẠT hoặc thiếu điểm")
