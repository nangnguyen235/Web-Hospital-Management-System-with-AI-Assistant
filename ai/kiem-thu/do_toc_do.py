"""Chạy trong image ai-model ở local, cô lập mạng. Đo riêng từng lượt suy luận và tìm tài liệu."""
import argparse
import json
import math
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from statistics import median

from app import CAU_HINH, khoi_tao
from mo_hinh import HetGio

HUONG_DAN = {
    "Đặt lịch khám": ["Cách đặt lịch khám?", "Làm sao để đặt lịch khám online?"],
    "Thanh toán và phí": ["Phí đặt khám là bao nhiêu?", "Phiếu chưa thanh toán giữ chỗ bao lâu?"],
    "Giờ khám và ngày đến khám": ["Giờ khám bệnh là mấy giờ?", "Đi khám lần đầu cần mang gì?"],
    "Sau khi khám": ["Xem kết quả xét nghiệm ở đâu?", "Cách đánh giá bác sĩ?"],
    "Tài khoản và hồ sơ": ["Quên mật khẩu phải làm sao?", "Cách đăng ký tài khoản?"],
}
CAU = [c for ds in HUONG_DAN.values() for c in ds]


def thong_ke(ms):
    if not ms:
        return {"n": 0}
    return {"n": len(ms), "p50_ms": round(median(ms), 1),
            "p95_ms": round(sorted(ms)[math.ceil(len(ms) * .95) - 1], 1)}


def do_rag(kho):
    ms, sai = [], []
    for muc, ds in HUONG_DAN.items():
        for cau in ds:
            start = time.perf_counter()
            kq = kho.tim(cau, ["CONG_KHAI"], 3)
            ms.append((time.perf_counter() - start) * 1000)
            if not any(d.tai_lieu == "huong-dan-thehos" and d.tieu_de == muc for d, _ in kq):
                sai.append(cau)
    for pv in (["CONG_KHAI"], ["CONG_KHAI", "BAC_SI"]):
        for cau in ("Đối soát giao dịch VNPAY", "Hướng dẫn ghi bệnh án"):
            if any(d.pham_vi not in pv for d, _ in kho.tim(cau, pv, 10)):
                raise ValueError("Kết quả ngoài phạm vi cho phép")
    return {**thong_ke(ms), "recall_at_3": 1 - len(sai) / len(ms), "sai": sai}


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--lap", type=int, default=1)
    ap.add_argument("--rag", action="store_true")
    args = ap.parse_args()
    tt = {}
    start = time.perf_counter()
    khoi_tao(tt, CAU_HINH)
    out = {"model": tt["ten"], "khoi_dong_ms": round((time.perf_counter() - start) * 1000, 1),
           "rag": do_rag(tt["kho"])}
    if args.rag:
        print(json.dumps(out, ensure_ascii=False))
        return
    src = Path("/tro-ly-ai")
    tools = json.loads((src / "cong-cu.json").read_text())
    khoa = json.loads(Path("/khoa-mau.json").read_text())
    nc = (src / "agent-ngu-canh.txt").read_text().replace("{HOM_NAY}", "2027-01-02 (Thứ Bảy)")
    nc = nc.replace("{DANH_SACH_KHOA}", "; ".join(f"{i}: {k}" for i, k in enumerate(khoa, 1)))
    system = [{"role": "system", "content": x.strip()} for x in
              [(src / "agent-he-thong.txt").read_text(), nc]]
    # Ba lượt giống nhau giữa các lần đo. Không lấy tin nhắn từ DB.
    history = [
        {"role": role, "content": msg} for pair in [
            ("Xin chào", "Chào bạn! Tôi có thể giúp bạn tìm lịch khám."),
            ("Có khoa nào?", "Bạn có thể xem danh mục khoa trên trang tìm bác sĩ."),
            ("Tôi có thể đặt cho mẹ được không?", "Bạn hãy chọn hồ sơ người đi khám khi đặt lịch."),
        ] for role, msg in zip(("user", "assistant"), pair)
    ]

    def do(i):
        start = time.monotonic()
        tin = system + history + [{"role": "user", "content": CAU[i]}]
        try:
            kq = tt["chat"].chat(tin, tools, 256, 0.0, start + 45)
            ten = [x["function"]["name"] for x in kq.goi_cong_cu]
            row = dict(prompt=kq.token_prompt, sinh=kq.token_sinh, tools=ten,
                       cho_ms=round(kq.giay_cho * 1000, 1), chuan_bi_ms=round(kq.giay_chuan_bi * 1000, 1))
        except HetGio as exc:
            row = {"loi": str(exc)}
        return dict(id=i, ms=round((time.monotonic() - start) * 1000, 1), **row)

    out["lan_dau"] = do(0)
    for n in (1, 2, 3):
        with ThreadPoolExecutor(n) as pool:
            rows = []
            for _ in range(args.lap):
                for i in range(0, len(CAU), n):
                    rows.extend(pool.map(do, range(i, min(i + n, len(CAU)))))
        out[f"dong_thoi_{n}"] = {**thong_ke([r["ms"] for r in rows if "loi" not in r]),
                                  "loi": sum("loi" in r for r in rows), "chi_tiet": rows}
    print(json.dumps(out, ensure_ascii=False))


if __name__ == "__main__":
    main()
