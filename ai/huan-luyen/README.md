# Huấn luyện trợ lý sức khỏe TheHos (agent gọi công cụ)

Fine-tune **Qwen2.5-1.5B-Instruct** (Apache-2.0) bằng **QLoRA** trên Kaggle (GPU T4, miễn phí). Mục tiêu là mô hình biết **chọn đúng 1 trong 6 công cụ** của backend, ghi tham số đúng, và trả lời an toàn: không chẩn đoán, không kê thuốc, không khuyên đổi thuốc; gặp ca nguy hiểm thì khuyên gọi 115. Kết quả là tệp GGUF Q4_K_M chạy bằng llama.cpp trên CPU, trong container `ai-model` (`ai/dich-vu/`).

## Các tệp

| Chạy ở đâu | Tệp | Việc |
| --- | --- | --- |
| Máy dev | `sinh_du_lieu.py` | Sinh hội thoại nhiều lượt có gọi công cụ và bộ đánh giá giữ riêng, ghi ra `dau-ra/kaggle/` (**8 tệp**). |
| Máy dev | `kich_ban.py`, `kich_ban_agent.py` | Chỉ chứa câu chữ: triệu chứng theo khoa, FAQ, câu tìm lịch, xem thông tin, tư vấn sức khỏe, câu từ chối. |
| Máy dev | `du_lieu_ngoai.py` | Tải **câu hỏi** của bộ `hungnm/vietnamese-medical-qa` vào `du-lieu/ngoai/` (gitignore). Không dùng lời đáp của bác sĩ. |
| Máy dev | `luat_backend.py` | Bản Python của luật backend (khoa, cấp cứu, che SĐT/CCCD). Đọc thẳng `luat.json` của backend. |
| Kaggle | `thehos_chatbot_kaggle.ipynb` | Kiểm môi trường, cài thư viện, rồi gọi từng bước của `huan_luyen.py` trong một tiến trình mới. |
| Kaggle | `huan_luyen.py` | Các bước `train` (QLoRA) → `gop-cham` → `gguf` → `dong-goi`, ra `thehos-mo-hinh.zip`. |
| Cả hai | `danh_gia.py` | Bộ chấm: chọn đúng công cụ ≥ 90 %, tham số đúng 100 %, JSON hợp lệ 100 %, đúng khoa ≥ 90 %, khuyên 115 100 %, đúng thông tin ≥ 80 %, không bịa khoa ≥ 95 %, **0** câu kê thuốc hay chẩn đoán. |

## Một nguồn, không chép tay

Mô hình phải thấy lúc train **đúng** những gì nó thấy lúc chạy. Vì vậy `sinh_du_lieu.py` đọc trực tiếp các tệp mà backend và `ai-model` dùng:

- prompt hệ thống `backend/.../tro-ly-ai/agent-he-thong.txt`;
- định nghĩa 6 công cụ `cong-cu.json`;
- luật khoa `luat.json`;
- bộ lọc đầu ra `loc-dau-ra.json`;
- tài liệu RAG `ai/kien-thuc/`, cắt đoạn bằng chính `ai/dich-vu/kien_thuc.py`.

Kết quả công cụ trong dữ liệu viết đúng định dạng của các lớp `*CongCu.java`. Sửa một trong các tệp trên thì phải **sinh lại dữ liệu và train lại**.

Mỗi mẫu có ngày "hôm nay" và id khoa ngẫu nhiên, để mô hình học cách đọc id từ prompt thay vì nhớ thuộc lòng. Lịch sử hội thoại chỉ gồm chữ, giống backend: backend không lưu các lượt gọi công cụ.

## Quy trình

```bash
python ai/huan-luyen/sinh_du_lieu.py --tai-ngoai    # 1. sinh dữ liệu (lần đầu tải câu hỏi công khai) → tải dau-ra/kaggle/ lên Kaggle
# 2. Kaggle: Add Input dataset (8 tệp) → Run All → ô 1–2 in OK → Save & Run All (Commit) → tải thehos-mo-hinh.zip (~1 GB)
bash scripts/nap-mo-hinh.sh --e5                    # 3. một lần: tải embedding multilingual-e5-small (ONNX)
bash scripts/nap-mo-hinh.sh --zip thehos-mo-hinh.zip   # 4. giải nén vào mo-hinh/, khởi động lại ai-model
python ai/huan-luyen/danh_gia.py --url http://localhost:18000 --bao-cao ai/huan-luyen/danh-gia.md   # 5. chấm bản Q4
```

Chưa có mô hình fine-tune thì dùng bản gốc để thử luồng trên máy dev:

```bash
bash scripts/nap-mo-hinh.sh --goc
```

Lệnh này tải bản GGUF chính thức của Qwen và cần đặt `HIS_AI_TEP_MO_HINH=qwen2.5-1.5b-instruct-q4_k_m.gguf` trong `.env`. Bản gốc chưa học luật an toàn của TheHos nên **không** dùng trên production.

## Kiểm tra

Chạy ở gốc repo, chỉ cần thư viện chuẩn:

```bash
python -B -m unittest discover -s ai/huan-luyen -p 'test_*.py'
```

Lệnh này kiểm luật Python với bộ câu dùng chung `luat-mau/cau.jsonl` (cùng bộ với `LuatTroLyTest.java`), và kiểm bộ lọc đầu ra với `loc-dau-ra.jsonl` (cùng bộ với `LocDauRaTest.java`). Riêng `sinh_du_lieu.py` sẽ dừng ngay nếu:

- câu mẫu vi phạm bộ lọc;
- công cụ hoặc tham số không có trong `cong-cu.json`;
- dữ liệu còn sót SĐT hoặc email;
- câu đánh giá lọt vào tập train.
