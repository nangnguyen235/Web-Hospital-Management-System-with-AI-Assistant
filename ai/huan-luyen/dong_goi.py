"""Đóng gói ngoại tuyến bằng thư viện chuẩn. Chỉ đưa nguồn TheHos vào ZIP."""
import zipfile
from pathlib import Path

DAY = Path(__file__).resolve().parent
AI = DAY.parent
BACKEND = AI.parent / "backend/modules/tro-ly-ai/src"
PUBLIC = BACKEND / "main/resources/tro-ly-ai"
SCRIPTS = (
    "bo_sung.py", "chuan_bi_du_lieu.py", "sinh_du_lieu.py", "du_lieu_ngoai.py",
    "kich_ban.py", "kich_ban_agent.py", "danh_gia.py", "bao_cao.py",
    "huan_luyen.py", "luat_backend.py", "yeu-cau-kaggle.txt",
)


def dong_goi(dest=AI / "input/thehos-input.zip"):
    files = [DAY / name for name in SCRIPTS]
    files += [PUBLIC / name for name in (
        "cong-cu.json", "agent-he-thong.txt", "agent-ngu-canh.txt", "luat.json", "loc-dau-ra.json"
    )]
    files += [AI / "input/hoi-thoai-tu-viet.jsonl", AI / "dich-vu/kien_thuc.py",
              BACKEND / "test/resources/luat-mau/khoa-mau.json"]
    files += sorted((AI / "kien-thuc/cong-khai").glob("*.md"))
    if len({f.name for f in files}) != len(files):
        raise ValueError("Có tên tệp trùng trong gói TheHos")
    tmp = dest.with_suffix(".zip.tmp")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as z:
        for f in files:
            z.write(f, f.name)
    tmp.replace(dest)
    return dest


if __name__ == "__main__":
    print(dong_goi())
