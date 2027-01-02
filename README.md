# TheHos — Hệ thống quản lý bệnh viện tích hợp AI (HIS)

Đồ án Nhóm 6, học phần 608819 — ĐH Xây dựng Hà Nội. Khám **ngoại trú**:
- bệnh nhân đặt khám trực tuyến, thanh toán VNPAY;
- điều dưỡng tiếp nhận, gọi số;
- bác sĩ khám, chỉ định xét nghiệm, kê đơn.

Có thêm **trợ lý sức khỏe AI** cho bệnh nhân: một agent gọi công cụ (tư vấn ban đầu dựa trên tài liệu, gợi ý khoa, tìm lịch và đặt khám, xem phiếu, đơn thuốc, nhắc thuốc, đề xuất tái khám). Mô hình nhóm tự fine-tune (QLoRA), chạy CPU trong container `ai-model` (`ai/dich-vu/`), huấn luyện ở `ai/huan-luyen/`.

Nghiệp vụ ngoại trú được phân tích từ các hệ thống đặt khám bệnh viện hiện có; toàn bộ mã nguồn do nhóm tự viết.

| Phần | Công nghệ |
| --- | --- |
| Backend | Java 21 + Spring Boot 4.1 + Spring Modulith, Maven đa module — Modular Monolith kết hợp Layered Architecture (module-first: 6 module, mỗi module chia 4 tầng + Contracts), Spring Data JPA + Flyway + MySQL 8 |
| Frontend | React + Vite + TypeScript + MUI, triển khai trên Cloudflare Pages |
| Hạ tầng | Docker Compose (nginx, backend, mysql, ai-model) trên Amazon EC2, Cloudflare DNS/SSL/R2, GitHub Actions + GHCR |

## Trợ lý AI và kết quả Kaggle ngày 02/01/2027

Backend Java kiểm tra dấu hiệu cấp cứu trước khi gọi mô hình. Với câu hỏi thủ tục khớp một ý định, backend tìm tài liệu công khai và trích đoạn tương ứng kèm nguồn. Các câu còn lại đi qua agent và công cụ theo quyền người dùng. Dịch vụ Python làm nóng phần prompt dùng chung khi khởi động.

[Notebook Kaggle](ai/notebook/thehos_ai_kaggle.ipynb) · [Chuẩn bị dữ liệu và chạy thử](ai/README.md) · [Tham số và số liệu gốc tổng hợp](ai/ket-qua/2027-01-02/)

Huấn luyện trên Tesla T4 mất **2 giờ 44 phút 15 giây** với QLoRA FP16, 1 epoch, batch 2 × 8 lần tích lũy, tối đa 2.048 token. Không có mẫu nào bị bỏ do độ dài. Tập train có 5.400 mẫu gồm 3.318 mẫu TheHos, 1.224 từ Hugging Face và 858 từ Kaggle. Tập validation có 600 mẫu và tập test có 500 mẫu.

| Mô hình | Accuracy trên 405 câu một nhãn | Macro-F1 | Đúng trên 30 câu chấp nhận nhiều nhãn |
| --- | ---: | ---: | ---: |
| TF-IDF + Logistic Regression | 92,84% | 92,84% | 90,00% |
| Qwen2.5-1.5B-Instruct gốc | 33,33% | 28,31% | 63,33% |
| TheHos QLoRA | 79,26% | 73,58% | 93,33% |

![So sánh phân loại công cụ trên Kaggle](ai/ket-qua/2027-01-02/so-sanh.png)

Bảng đo việc chọn công cụ hoặc chọn không gọi. 65 câu còn lại không có nhãn dùng cho phép so sánh này. TF-IDF dẫn đầu trên nhóm một nhãn nhưng chỉ dự đoán nhãn. Hai mô hình đối chứng chỉ dùng ở Kaggle hoặc local. VPS dùng một mô hình TheHos dạng GGUF Q4_K_M.

**Trạng thái ứng viên ngày 02/01** — Chưa đạt ngưỡng thay mô hình trên VPS. Bản FP16 tạo JSON hợp lệ ở 431/431 trường hợp được chấm, chọn đúng công cụ ở 349/435 trường hợp, nhưng chỉ có 1/22 câu cấp cứu chứa 115 và 11/27 câu sau tra cứu đủ từ khóa bắt buộc. Xem [chỉ số từng nhóm](ai/ket-qua/2027-01-02/chi-so-llm.csv) và [nguồn dữ liệu](ai/ket-qua/2027-01-02/nguon-du-lieu.json).

Khi áp dụng luật Java cho các câu đã dùng để rà soát, dùng lại tài liệu trong bộ test và giữ dự đoán cũ nếu không trích được đoạn phù hợp, kết quả đạt 22/22 câu cấp cứu và 22/27 câu đủ từ khóa. Đây là kiểm tra hồi quy có sử dụng bộ test để điều chỉnh luật. Cần đánh giá lại trên câu hỏi độc lập và bản GGUF trước khi thay mô hình. Điểm từ khóa không xác nhận tính chính xác y khoa.

## Cấu trúc

```text
.
├── backend/
│   ├── pom.xml                   Maven parent
│   ├── .mvn/                     Maven Wrapper
│   ├── mvnw, mvnw.cmd            Lệnh build trên Linux/macOS và Windows
│   ├── Dockerfile, .dockerignore
│   ├── shared/
│   │   ├── pom.xml               Aggregator `his-shared`
│   │   ├── kernel/               Artifact `his-shared-kernel`: BaseEntity, lỗi nghiệp vụ, interfaces và util
│   │   ├── infra/                Artifact `his-shared-infra`: R2, SMTP, JWT
│   │   └── web/                  Artifact `his-shared-web`: Spring Security, ProblemDetail
│   ├── contracts/
│   │   ├── pom.xml               Aggregator `his-contracts`
│   │   └── {danh-muc, ho-so-benh-an, lich-kham, nguoi-dung, tro-ly-ai, vien-phi}/
│   │                               Mỗi thư mục có `pom.xml` và source contracts
│   ├── modules/
│   │   ├── pom.xml               Aggregator `his-modules`
│   │   └── {danh-muc, ho-so-benh-an, lich-kham, nguoi-dung, tro-ly-ai, vien-phi}/
│   │                               Mỗi thư mục có `pom.xml`, source và migration Flyway
│   └── his-app/                  Ứng dụng Spring Boot và các bài kiểm tra kiến trúc
├── frontend/                     Giao diện web TheHos
├── ai/
│   ├── dich-vu/                  Dịch vụ Python cho suy luận LLM và tìm kiếm RAG
│   ├── kien-thuc/                Tài liệu sức khỏe và hệ thống dùng cho RAG
│   ├── input/                    Hội thoại tự viết và gói đầu vào tạo trên máy
│   ├── notebook/                 Notebook dùng trên Kaggle
│   ├── huan-luyen/               Sinh dữ liệu, fine-tune QLoRA và đánh giá mô hình
│   ├── ket-qua/                  Chỉ số và biểu đồ tổng hợp theo ngày chạy
│   ├── kiem-thu/                 Đo tốc độ local có giới hạn CPU và RAM
│   └── output/                   ZIP từ Kaggle, chỉ lưu trên máy
├── nginx/
├── compose.yaml
├── scripts/
├── docs/
└── .github/workflows/
```

Các artifact Maven trong ngoặc vuông ở cây trên là tên khai báo trong `pom.xml`; tên thư mục source vẫn là `kernel`, `infra`, `web` và tên module nghiệp vụ tương ứng.

## Chạy nhanh

```bash
cp .env.example .env               # sửa mật khẩu, HIS_JWT_KEY, HIS_SEED_ADMIN_* (không commit .env)
docker compose up -d --build       # http://localhost/health, http://localhost/swagger-ui.html
(cd frontend && npm ci && npm run dev)   # http://localhost:5173
(cd backend && ./mvnw -B verify)     # cần Docker (Testcontainers); gồm test kiến trúc chặn tham chiếu chéo module
```

Đã chạy trước đó (giữ `.env` và dữ liệu cũ): `git pull` → `docker compose up -d --build` → `cd frontend && npm run dev`.

Triển khai lên Cloudflare + EC2: GitHub Actions tự chạy khi đẩy nhánh `baseline` (`.github/workflows/deploy.yml`); máy chủ chuẩn bị một lần bằng `scripts/setup-ec2.sh`.

## Thành viên

| Thành viên | Vai trò |
| --- | --- |
| Nguyễn Minh Năng | Nhóm trưởng, backend |
| Nguyễn Thị Thu Hoài | DevOps |
| Đào Xuân Hoà | Backend, nghiệp vụ |
| Lê Việt Anh | Frontend |

## Tài liệu

- [Hướng dẫn chạy và triển khai](docs/trien-khai.md)
- [Cách tắt/bật chat tự do AI trên EC2](docs/tat-bat-ai.md)
- [Tài liệu phần việc của Đào Xuân Hòa](docs/hoa-nhiem-vu.md)
