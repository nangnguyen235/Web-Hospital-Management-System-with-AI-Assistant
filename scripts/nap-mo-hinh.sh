#!/usr/bin/env bash
# Nạp mô hình cho container ai-model (trợ lý AI, BR-23). Chạy ở thư mục chứa compose.yaml:
# EC2 là /opt/his, máy dev là gốc repo (Git Bash). ai-model đọc ./mo-hinh/ (chỉ đọc) khi khởi động — script chỉ đặt tệp
# vào đúng chỗ rồi khởi động lại container. ai-model KHÔNG có Internet nên mọi tệp phải tải về trước ở đây.
#
#   bash scripts/nap-mo-hinh.sh --zip F   giải nén F = thehos-mo-hinh.zip (Output của notebook Kaggle) vào ./mo-hinh/
#   bash scripts/nap-mo-hinh.sh --e5      tải embedding multilingual-e5-small (ONNX, ~120 MB, MIT) vào ./mo-hinh/e5-small/
#   bash scripts/nap-mo-hinh.sh --tu-r2   tải ./mo-hinh/ từ bucket sao lưu (rclone remote r2-sao-luu, trên EC2)
#   bash scripts/nap-mo-hinh.sh --sao-luu đẩy GGUF + e5-small + thong-tin.json trong ./mo-hinh/ lên bucket sao lưu
#   bash scripts/nap-mo-hinh.sh --goc     CHỈ máy dev, chưa fine-tune: tải Qwen2.5-1.5B-Instruct GGUF Q4_K_M chính thức;
#                                         đặt HIS_AI_TEP_MO_HINH=qwen2.5-1.5b-instruct-q4_k_m.gguf trong .env.
#                                         Bản gốc chưa học luật an toàn của TheHos — KHÔNG dùng trên production.
#   bash scripts/nap-mo-hinh.sh           chỉ kiểm tệp có đủ rồi khởi động lại ai-model
set -euo pipefail

THU_MUC=./mo-hinh
REMOTE="${HIS_MO_HINH_REMOTE:-r2-sao-luu:thehos-sao-luu/mo-hinh}"
TEP_GGUF="${HIS_AI_TEP_MO_HINH:-$(sed -n 's/^HIS_AI_TEP_MO_HINH=//p' .env 2>/dev/null | tr -d '\r' | tail -1)}"
TEP_GGUF="${TEP_GGUF:-thehos-agent-q4_k_m.gguf}"
URL_GOC="https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
URL_E5="https://huggingface.co/Xenova/multilingual-e5-small/resolve/main"
CHE_DO="${1:-}"

case "$CHE_DO" in
  ""|--e5|--tu-r2|--sao-luu|--goc) ;;
  --zip) GOI="${2:-}"; [ -f "$GOI" ] || { echo "Không thấy file zip: ${GOI:-<chưa ghi đường dẫn>}"; exit 2; } ;;
  *) echo "Tham số không hợp lệ: $CHE_DO (xem đầu file)"; exit 2 ;;
esac

giai_nen() {   # Python có sẵn ở máy dev và EC2 Ubuntu; GNU tar không đọc được zip, unzip chưa chắc đã cài
  local py=""
  for c in python3 python; do   # bỏ qua python3 "giả" của Microsoft Store (chạy là lỗi)
    if "$c" -c 'import zipfile' >/dev/null 2>&1; then py="$c"; break; fi
  done
  [ -n "$py" ] || { echo "Cần Python 3 để giải nén $1"; exit 1; }
  "$py" - "$1" "$THU_MUC" <<'PY'
import sys, zipfile
sys.stdout.reconfigure(encoding="utf-8"); sys.stderr.reconfigure(encoding="utf-8")   # console Windows mặc định cp1252
goi, dich = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(goi) as z:
    ten = z.namelist()
    if not any(t.endswith(".gguf") for t in ten):
        sys.exit(f"{goi} không có tệp .gguf — không phải file Output của notebook Kaggle")
    la = [t for t in ten if "/" in t or "\\" in t or t.startswith(".")]
    if la:
        sys.exit(f"{goi} có đường dẫn lạ {la} — dừng, không giải nén")
    if z.testzip() is not None:
        sys.exit(f"{goi} bị hỏng — tải lại từ tab Output của Kaggle")
    z.extractall(dich)
    for t in ten:
        print(f"  {t:36s} {z.getinfo(t).file_size / 1e6:8.1f} MB")
PY
}

tai() {   # tai <url> <đích> — tải vào tệp tạm rồi đổi tên, đứt giữa chừng không để lại tệp hỏng
  curl -fL --retry 3 -o "$2.tai" "$1" && mv "$2.tai" "$2"
}

mkdir -p "$THU_MUC/e5-small"   # tạo trước để thư mục thuộc user hiện tại (Docker tự tạo thì thuộc root)
case "$CHE_DO" in
  --zip)     echo "Giải nén $GOI → $THU_MUC/"; giai_nen "$GOI" ;;
  --e5)      tai "$URL_E5/onnx/model_quantized.onnx" "$THU_MUC/e5-small/model_quantized.onnx"
             tai "$URL_E5/tokenizer.json" "$THU_MUC/e5-small/tokenizer.json" ;;
  --tu-r2)   rclone copy "$REMOTE" "$THU_MUC" --progress ;;
  --sao-luu) rclone copy "$THU_MUC" "$REMOTE" --include '*.gguf' --include 'e5-small/**' --include 'thong-tin.json' --progress
             echo "Đã đẩy lên $REMOTE"; exit 0 ;;
  --goc)     echo "CẢNH BÁO: mô hình gốc chưa fine-tune — chỉ để thử trên máy dev."
             TEP_GGUF="qwen2.5-1.5b-instruct-q4_k_m.gguf"
             [ -f "$THU_MUC/$TEP_GGUF" ] || tai "$URL_GOC" "$THU_MUC/$TEP_GGUF" ;;
  "")        ;;
esac

for t in "$TEP_GGUF" e5-small/model_quantized.onnx e5-small/tokenizer.json; do
  [ -s "$THU_MUC/$t" ] || { echo "Thiếu $THU_MUC/$t — xem các tham số ở đầu file (--zip, --e5, --tu-r2)"; exit 1; }
done

HIS_AI_TEP_MO_HINH="$TEP_GGUF" docker compose up -d --force-recreate ai-model
echo "Chờ ai-model nạp mô hình và dựng chỉ mục (tối đa 4 phút)…"
for _ in $(seq 1 48); do
  TT="$(docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q ai-model)" 2>/dev/null || echo khong-co)"
  [ "$TT" = "healthy" ] && { echo "ai-model sẵn sàng với $TEP_GGUF"; exit 0; }
  sleep 5
done
docker compose logs --tail 50 ai-model
echo "ai-model chưa healthy (trạng thái: $TT)"; exit 1
