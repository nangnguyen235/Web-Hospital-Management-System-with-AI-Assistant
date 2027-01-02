"""Đo AI trong container cục bộ, không đổi model đang chạy hoặc mở cổng."""
import argparse
import json
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "backend/modules/tro-ly-ai/src"
OUT = ROOT / "ai/output"
sys.path.insert(0, str(ROOT / "scripts"))
import kiem_tra_mo_hinh as kt


def chay(model, args):
    cmd = ["docker", "run", "--rm", "--pull=never", "--network=none", "--cpus=2", "--memory=2g",
           "--memory-swap=2g", "--read-only", "--tmpfs", "/tmp", "-e", "PYTHONPATH=/app",
           "-e", "HIS_AI_MO_HINH=/model.gguf"]
    if args.cu:
        cmd.extend(["-e", "HIS_AI_PROMPT=", "-e", "HIS_AI_GIAY_CHO_KHOA=2"])
    for file, dest in [
        (ROOT / "ai/dich-vu", "/app"),
        (ROOT / "ai/kiem-thu", "/test"),
        (model, "/model.gguf"),
        (ROOT / "mo-hinh/e5-small", "/mo-hinh/e5-small"),
        (ROOT / "ai/kien-thuc", "/kien-thuc"),
        (SRC / "main/resources/tro-ly-ai", "/tro-ly-ai"),
        (SRC / "test/resources/luat-mau/khoa-mau.json", "/khoa-mau.json"),
    ]:
        if not file.exists():
            raise FileNotFoundError(file)
        cmd.extend(["-v", f"{file}:{dest}:ro"])
    cmd.extend(["his-ai-model:dev", "python", "/test/do_toc_do.py", "--lap", str(args.lap)])
    if args.rag:
        cmd.append("--rag")
    result = subprocess.run(cmd, stdout=subprocess.PIPE, check=True)
    return json.loads(result.stdout)


if __name__ == "__main__":
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--goi", type=Path, help="ZIP mới từ Kaggle. Mặc định dùng GGUF hiện tại")
    ap.add_argument("--cu", action="store_true", help="Không làm nóng, chờ khóa 2 giây")
    ap.add_argument("--lap", type=int, default=1, help="Số lần lặp 10 câu ở từng mức đồng thời")
    ap.add_argument("--rag", action="store_true", help="Chỉ đo tìm tài liệu")
    args = ap.parse_args()
    if args.lap < 1:
        ap.error("--lap phải lớn hơn 0")
    OUT.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        model = ROOT / "mo-hinh" / kt.GGUF
        if args.goi:
            info = kt.kiem_tra(args.goi, Path(tmp))
            model = Path(tmp) / kt.GGUF
        data = chay(model, args)
        data["model"] = model.name
        data["goi"] = info["sha256"] if args.goi else None
    ten = ("rag" if args.rag else "toc-do") + ("-ung-vien" if args.goi else "-hien-tai")
    file = OUT / (ten + ("-cu" if args.cu else "-moi") + ".json")
    file.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    print(file)
    for k, v in data.items():
        if isinstance(v, dict):
            print(k, {key: val for key, val in v.items() if key != "chi_tiet"})
