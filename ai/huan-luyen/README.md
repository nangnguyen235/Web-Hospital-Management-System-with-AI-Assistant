# Mã huấn luyện TheHos

Xem [hướng dẫn chuẩn bị input, chạy Kaggle và đọc output](../README.md).

| Tệp | Trách nhiệm |
|---|---|
| `dong_goi.py` | Tạo gói TheHos ngoại tuyến trên máy nhóm |
| `chuan_bi_du_lieu.py` | Ghép dữ liệu trong phiên Kaggle, tách theo nhóm và xuất thống kê |
| `du_lieu_ngoai.py` | Đọc ViMedical CSV và Hugging Face Parquet, lọc và gắn nhãn |
| `sinh_du_lieu.py`, `kich_ban*.py`, `bo_sung.py` | Tạo hội thoại và kịch bản đánh giá |
| `luat_backend.py` | Áp dụng luật cùng nguồn với backend |
| `huan_luyen.py` | Chấm Qwen gốc, train QLoRA, gộp và chuyển GGUF |
| `danh_gia.py` | Chấm câu trả lời, hỗ trợ chấm lại GGUF |
| `bao_cao.py` | Baseline TF-IDF, phân tích dự đoán, biểu đồ và bảng so sánh |
| `yeu-cau-kaggle.txt` | Phụ thuộc của notebook |

Từ thư mục gốc dự án chạy kiểm thử ngoại tuyến.

```powershell
python -B -m unittest discover -s ai/huan-luyen -p 'test_*.py'
```

Các bài kiểm tra bao gồm luật mẫu của Java, bộ lọc, cấu trúc gói, chọn nguồn dữ liệu và cú pháp notebook. Chúng không huấn luyện mô hình.
