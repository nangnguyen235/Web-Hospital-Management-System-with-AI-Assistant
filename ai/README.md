# TheHos AI

## Hai tệp cần dùng

| Tệp | Dùng ở đâu |
|---|---|
| [thehos_ai_kaggle.ipynb](notebook/thehos_ai_kaggle.ipynb) | Import Notebook trên Kaggle |
| `ai/input/thehos-input.zip` (tạo bằng lệnh bên dưới) | Tạo Dataset riêng tư trên Kaggle rồi gắn vào notebook |

Tạo lại ZIP sau khi đổi code, kịch bản, prompt, luật hoặc tài liệu công khai. Từ thư mục gốc dự án chạy lệnh sau bằng Python 3.11 trở lên.

```powershell
python ai/huan-luyen/dong_goi.py
```

Bước này chạy ngoại tuyến bằng thư viện chuẩn. ZIP gồm hội thoại nhóm tự viết, kịch bản, prompt, luật, định nghĩa công cụ, tài liệu công khai và các script cần cho Kaggle. Git bỏ qua ZIP sinh tự động. Các bản dữ liệu từng tải trong thư mục cũ không còn được sử dụng.

## Chạy trên Kaggle

1. Import notebook và gắn đúng một phiên bản của Dataset TheHos. Notebook nhận cả ZIP và thư mục đã được Kaggle giải nén.
2. Dùng **Add Input** để gắn [ViMedical Disease](https://www.kaggle.com/datasets/pb30025030/vimedical-disease). Notebook tìm `ViMedical_Disease.csv` dưới `/kaggle/input`.
3. Với [vietnamese-medical-qa](https://huggingface.co/datasets/hungnm/vietnamese-medical-qa), giữ `HF_PARQUET=""` để notebook tự lấy tệp từ Hugging Face trong phiên Kaggle. Nếu đã gắn đúng dataset đó ở dạng Parquet, dán đường dẫn của tệp vào `HF_PARQUET` ở ô 1. Cần cột `question`.
4. Chọn GPU T4, bật Internet để cài thư viện, lấy Qwen và llama.cpp. Chạy đến ô 4 để xem số liệu và kiểm tra nguồn. Các tập train, validation, test được tạo tại `/tmp/thehos-data` trong phiên Kaggle.
5. Xem tham số ở ô 5. Chạy tiếp đến hết hoặc dùng **Run All**. Khi cùng dữ liệu và cấu hình, checkpoint trong phiên được dùng lại. Đổi phiên có thể mất checkpoint.
6. Kiểm tra hai gói trong Output. Giữ Dataset, notebook và kết quả ở chế độ riêng tư vì có các câu hỏi sức khỏe. Rà soát mẫu, nhãn tự động và quyền sử dụng trước khi chia sẻ.

ViMedical của Phuc Nguyen và Dao Thong dùng [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). Dự án dùng cho nghiên cứu phi thương mại, lọc trùng và thay đổi câu kết. Cột Disease chỉ để phân nhóm. Nguồn Hugging Face dùng cột câu hỏi. Xem phiên bản đầu vào theo SHA-256 ở `so-lieu/nguon-du-lieu.json`.

## Đọc kết quả

- Giải nén `thehos-ket-qua.zip` vào `ai/output/`. Mở `bao-cao.html` hoặc `so-sanh.xlsx`. Các thư mục `tham-so/`, `so-lieu/`, `bieu-do/` chứa cấu hình, số đo và biểu đồ. Tệp test đã xử lý đi kèm để chấm lại GGUF.
- TF-IDF + Logistic Regression chỉ dự đoán công cụ. So sánh với Qwen gốc và TheHos QLoRA trên cùng nhãn đơn. Xem riêng các câu nhiều đáp án, bộ hồi quy và bộ mới. Điểm sau mô phỏng luật Python không thay thế kiểm thử tích hợp Java.
- `thehos-mo-hinh.zip` chỉ có TheHos GGUF Q4_K_M và `thong-tin.json`. Việc tạo được ZIP chưa chứng minh mô hình đạt ngưỡng. Không nạp hai mô hình đối chứng lên VPS.
- Dịch vụ [Python](dich-vu/) đọc GGUF và E5 từ `mo-hinh/` ở gốc dự án. [Kho RAG](kien-thuc/) độc lập với tập huấn luyện. Java điều phối công cụ và kiểm soát truy cập.

## Kiểm tra khi train xong

Để `thehos-mo-hinh.zip` vào `ai/output/`. Giải nén gói kết quả như trên. Chạy từ gốc dự án.

```powershell
python -X utf8 scripts/kiem_tra_mo_hinh.py ai/output/thehos-mo-hinh.zip
python -X utf8 ai/huan-luyen/danh_gia.py --cham-lai ai/output/so-lieu/du-doan.jsonl --model Qwen
python -X utf8 ai/huan-luyen/danh_gia.py --cham-lai ai/output/so-lieu/du-doan.jsonl --model TheHos
```

Hai lệnh chấm lại dùng dự đoán có sẵn và ghi `danh-gia-qwen.md`, `danh-gia-thehos.md` vào `ai/output/`. Không cần GPU hoặc tải dữ liệu huấn luyện. Mã thoát 1 báo chưa đạt đủ tiêu chí. Có thể thêm `--he-thong` để xem kết quả mô phỏng luật. Nếu phiên Kaggle dùng bộ chấm cũ, số liệu có thể khác khi mô hình sinh JSON sai hoặc thiếu thẻ đóng. Bảng tính gốc vẫn được giữ nguyên.

Lệnh kiểm tra ZIP chỉ đọc, kiểm tra tên tệp, thông tin QLoRA, phần đầu GGUF, kích thước và SHA-256. Nó không xác minh nguồn phát hành hay chất lượng. Lệnh nạp riêng `scripts/nap-mo-hinh.sh --zip` dùng lại bước kiểm tra này, giữ bản cũ với đuôi `.bak` và khởi động lại dịch vụ. Lệnh nạp không chặn gói có điểm FP16 thấp. Hãy xem kết quả chấm trước khi quyết định thay mô hình.

### Đo riêng trên máy local

Cần Docker, image `his-ai-model:dev` và `mo-hinh/e5-small`. Container thử giới hạn 2 CPU, 2 GiB, tắt mạng và chỉ đọc dữ liệu. Gói mới được giải nén vào thư mục tạm riêng và xóa sau khi đo. Không thay đổi dịch vụ đang chạy.

```powershell
python -X utf8 ai/kiem-thu/chay_local.py --cu
python -X utf8 ai/kiem-thu/chay_local.py
python -X utf8 ai/kiem-thu/chay_local.py --goi ai/output/thehos-mo-hinh.zip
```

`--cu` tắt làm nóng và dùng thời gian chờ khóa 2 giây. Dùng `--lap 3` để lặp bộ 10 câu ba lần, hoặc `--rag` để chỉ đo truy xuất tài liệu. JSON trong `ai/output/` ghi kết quả theo cấu hình. Xem [số đo và giới hạn](kiem-thu/README.md).

Sau khi đã nạp ứng viên vào môi trường thử riêng và mở cổng local 18000, có thể chấm GGUF từ gốc dự án.

```powershell
python ai/huan-luyen/danh_gia.py --url http://localhost:18000 --bao-cao ai/output/danh-gia-gguf.md
```

Xem [phân công mã nguồn và lệnh kiểm thử](huan-luyen/README.md).
