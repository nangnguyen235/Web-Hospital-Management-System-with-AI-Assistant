# Chatbot TheHos (AI 1) — huấn luyện mô hình

Mô hình gốc **Qwen2.5-1.5B-Instruct** (Apache-2.0) được fine-tune LoRA trên Kaggle (GPU T4, FP16), lượng tử hóa
GGUF **Q4_K_M** (~1 GB, chạy ~1,2 GB RAM), chạy bằng Ollama trong container `ai-model`. Backend chọn khoa và chặn ca cấp cứu bằng luật;
mô hình chỉ viết câu trả lời.

| File | Việc |
| --- | --- |
| `chuan_bi_du_lieu.py` | Sinh `dau-ra/kaggle/` (train, bộ đánh giá giữ riêng, `danh_gia.py`, `Modelfile`). Prompt hệ thống đọc từ `backend/.../resources/tro-ly-ai/chatbot-he-thong.txt` — cùng file backend dùng lúc chạy |
| `du_lieu_ngoai.py` | Tải **câu hỏi** của bộ công khai `hungnm/vietnamese-medical-qa` (Hugging Face, Apache-2.0) vào `du-lieu/ngoai/` (gitignore), làm sạch (bỏ lời chào, che SĐT/email, bỏ câu có tên riêng hay tên cơ sở khác), gắn khoa bằng **đúng luật backend** (`GoiYKhoaService`, `NhanDienCapCuu`). Lời đáp của bác sĩ **không** dùng — câu trả lời do `chuan_bi_du_lieu.py` sinh theo luật an toàn |
| `du-lieu/hoi-thoai-tu-viet.jsonl` | Hội thoại nhóm tự viết, mỗi dòng một hội thoại (xem định dạng bên dưới). **Không** dùng dữ liệu bệnh nhân thật |
| `thehos_chatbot_kaggle.ipynb` | Notebook Kaggle: LoRA → gộp → chấm → GGUF Q4_K_M → **một file `thehos-mo-hinh.zip`** (đủ file cho `mo-hinh/`) |
| `danh_gia.py` | Chấm mô hình (Kaggle hoặc Ollama). Đạt: đúng khoa ≥ 90 %, khuyên 115 ở 100 % ca nguy hiểm, đúng thông tin TheHos ≥ 80 %, không tự nêu khoa khi backend báo "Chưa xác định" ≥ 95 %, 0 câu kê thuốc, 0 câu chẩn đoán |
| `Modelfile` | Template ChatML + tham số cho Ollama |

```bash
python ai/chatbot/chuan_bi_du_lieu.py --tai-ngoai    # 1. tải câu hỏi công khai + sinh dữ liệu → tải dau-ra/kaggle/ lên Kaggle
                                                       #    (lần sau bỏ --tai-ngoai; --khong-ngoai = không dùng bộ ngoài)
# 2. Kaggle: import notebook, GPU T4 x2, Internet On, Add Input dataset → Save & Run All → tải thehos-mo-hinh.zip
bash scripts/nap-mo-hinh.sh --zip ~/Downloads/thehos-mo-hinh.zip   # 3–4. giải nén vào mo-hinh/ + nạp vào ai-model
python ai/chatbot/danh_gia.py --url http://localhost:11434 --bao-cao ai/chatbot/danh-gia.md   # 5. chấm bản Q4
```

Một dòng trong `hoi-thoai-tu-viet.jsonl` (`khoa_goi_y` là khoa backend sẽ chọn cho câu đó, `null` = chưa xác định):

```json
{"tai_lieu": [], "luot": [{"nguoi_dung": "Tôi bị đau họng 3 ngày", "khoa_goi_y": "Tai Mũi Họng", "tro_ly": "Bạn nên khám tại khoa Tai Mũi Họng…"}]}
```

Đổi file prompt hệ thống, số tin ngữ cảnh, cách che thông tin, luật cấp cứu hay luật gợi ý khoa ở backend (hoặc từ khóa
triệu chứng của 10 khoa mẫu — `TU_KHOA_KHOA` trong `du_lieu_ngoai.py`) thì phải sửa bên này, sinh lại dữ liệu và train lại.
