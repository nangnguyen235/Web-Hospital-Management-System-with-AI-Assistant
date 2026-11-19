#!/usr/bin/env bash
# Nạp mô hình chatbot AI 1 vào container ai-model (Ollama). Chạy ở thư mục chứa compose.yaml:
# EC2 là /opt/his, máy dev là gốc repo (Git Bash). Chỉ cần chạy khi đổi mô hình — mô hình nằm trong volume ollama_data.
#
#   bash scripts/nap-mo-hinh.sh --zip F     giải nén F = thehos-mo-hinh.zip (file Output DUY NHẤT của notebook Kaggle)
#                                           vào ./mo-hinh/ rồi nạp — cách thường dùng sau mỗi lần train
#   bash scripts/nap-mo-hinh.sh             dùng .gguf + Modelfile đã có sẵn trong ./mo-hinh/
#   bash scripts/nap-mo-hinh.sh --tu-r2    tải ./mo-hinh/ từ bucket sao lưu trước (rclone remote r2-sao-luu, trên EC2)
#   bash scripts/nap-mo-hinh.sh --sao-luu   đẩy .gguf + Modelfile trong ./mo-hinh/ lên bucket sao lưu (giữ bản đang chạy)
#   bash scripts/nap-mo-hinh.sh --goc       chưa train xong: dùng mô hình gốc qwen2.5:0.5b, cùng template với bản tự train
#                                           CHỈ để thử trên máy dev — bản gốc vẫn kê thuốc kèm liều dù prompt cấm
#                                           (đo 2026-11-18), KHÔNG dùng trên production.
#
# Tên mô hình = HIS_AI_MODEL_CHAT (mặc định thehos-chatbot) → backend không phải sửa gì khi thay mô hình.
set -euo pipefail

TEN="${HIS_AI_MODEL_CHAT:-thehos-chatbot}"
REMOTE="${HIS_MO_HINH_REMOTE:-r2-sao-luu:thehos-sao-luu/mo-hinh}"
MAU_MODELFILE="ai/chatbot/Modelfile"     # deploy.yml chép file này lên /opt/his/ai/chatbot/
THU_MUC=./mo-hinh
CHE_DO="${1:-}"

case "$CHE_DO" in
  ""|--tu-r2|--sao-luu|--goc) ;;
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
    if "Modelfile" not in ten or not any(t.endswith(".gguf") for t in ten):
        sys.exit(f"{goi} không có Modelfile + .gguf — không phải file Output của notebook Kaggle")
    la = [t for t in ten if "/" in t or "\\" in t or t.startswith(".")]
    if la:
        sys.exit(f"{goi} có đường dẫn lạ {la} — dừng, không giải nén")
    if z.testzip() is not None:
        sys.exit(f"{goi} bị hỏng — tải lại từ tab Output của Kaggle")
    z.extractall(dich)
    for t in ten:
        print(f"  {t:32s} {z.getinfo(t).file_size / 1e6:8.1f} MB")
PY
}

mkdir -p "$THU_MUC"     # tạo trước để thư mục thuộc user hiện tại (Docker tự tạo thì thuộc root)
case "$CHE_DO" in
  --zip)     echo "Giải nén $GOI → $THU_MUC/"; giai_nen "$GOI" ;;
  --tu-r2)   rclone copy "$REMOTE" "$THU_MUC" --progress ;;
  --sao-luu) rclone copy "$THU_MUC" "$REMOTE" --include '*.gguf' --include 'Modelfile' --include 'thong-tin.json' --progress
             echo "Đã đẩy lên $REMOTE"; exit 0 ;;
  --goc)     [ -f "$MAU_MODELFILE" ] || { echo "Thiếu $MAU_MODELFILE"; exit 1; }
             sed 's|^FROM .*|FROM qwen2.5:0.5b|' "$MAU_MODELFILE" > "$THU_MUC/Modelfile.goc" ;;
  "")        ;;
esac

docker compose up -d ai-model
for _ in $(seq 1 30); do
  docker compose exec -T ai-model ollama list >/dev/null 2>&1 && break
  sleep 2
done

if [ "$CHE_DO" = "--goc" ]; then
  echo "CẢNH BÁO: mô hình gốc chưa fine-tune có thể kê thuốc, chẩn đoán — chỉ dùng để thử trên máy dev."
  docker compose exec -T ai-model ollama pull qwen2.5:0.5b
  docker compose exec -T ai-model ollama create "$TEN" -f /mo-hinh/Modelfile.goc
else
  [ -f "$THU_MUC/Modelfile" ] || { echo "Thiếu $THU_MUC/Modelfile — chạy: bash scripts/nap-mo-hinh.sh --zip <đường dẫn>/thehos-mo-hinh.zip"; exit 1; }
  GGUF="$(sed -n 's|^FROM \./||p' "$THU_MUC/Modelfile" | tr -d '\r')"
  [ -n "$GGUF" ] && [ -f "$THU_MUC/$GGUF" ] || { echo "Thiếu file .gguf ghi ở dòng FROM của Modelfile: $THU_MUC/$GGUF"; exit 1; }
  docker compose exec -T ai-model ollama create "$TEN" -f /mo-hinh/Modelfile
fi

docker compose exec -T ai-model ollama list
echo "Thử: docker compose exec ai-model ollama run $TEN 'Tôi bị đau họng 3 ngày, nên khám khoa nào?'"
