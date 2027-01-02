# TheHos — Hệ thống quản lý bệnh viện tích hợp AI (HIS)

Đồ án — ĐH Xây dựng Hà Nội. Khám **ngoại trú**:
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

## Cấu trúc

```text
backend/                          Toàn bộ backend Java: pom.xml, mvnw, Dockerfile
  shared/kernel                   Abstraction dùng chung (BaseEntity, lỗi nghiệp vụ, IStorageService, IEmailService, util)
  shared/infra                    Cài đặt hạ tầng: Cloudflare R2, SMTP, JWT
  shared/web                      Spring Security, xử lý lỗi tập trung (ProblemDetail)
  contracts/<module>/             Interface hỏi/lệnh + sự kiện cho module khác (pom gom: phụ thuộc chung khai một lần)
  modules/<module>/               nguoi-dung, danh-muc, lich-kham, ho-so-benh-an, vien-phi, tro-ly-ai:
                                  module-first; bên trong mỗi module chia 4 tầng:
                                  entity/constant · services/dto · repository/config · controller + Flyway
                                  (pom gom khai phụ thuộc chung; pom từng module chỉ ghi contracts nó dùng)
  his-app/                        Ứng dụng Spring Boot, ModularityTests (Spring Modulith), KienTrucTests + SoDoModuleTests (ArchUnit, sinh sơ đồ module)
frontend/                         Giao diện web TheHos
ai/dich-vu/                       Dịch vụ Python cho suy luận LLM và tìm kiếm RAG
ai/kien-thuc/                     Tài liệu sức khỏe và hệ thống dùng cho RAG
ai/huan-luyen/                    Sinh dữ liệu, fine-tune QLoRA và đánh giá mô hình
nginx/  compose.yaml  scripts/  docs/  .github/workflows/
```

## Chạy nhanh

```bash
cp .env.example .env               # sửa mật khẩu, HIS_JWT_KEY, HIS_SEED_ADMIN_* (không commit .env)
docker compose up -d --build       # http://localhost/health, http://localhost/swagger-ui.html
cd frontend && npm ci && npm run dev   # http://localhost:5173
cd backend && ./mvnw -B verify     # cần Docker (Testcontainers); gồm test kiến trúc chặn tham chiếu chéo module
```

Đã chạy trước đó (giữ `.env` và dữ liệu cũ): `git pull` → `docker compose up -d --build` → `cd frontend && npm run dev`.

Triển khai lên Cloudflare + EC2: GitHub Actions tự chạy khi đẩy nhánh `baseline` (`.github/workflows/deploy.yml`); máy chủ chuẩn bị một lần bằng `scripts/setup-ec2.sh`.

## Thành viên

| Thành viên | Vai trò |
| --- | --- |
| Nguyễn Minh Năng | Nhóm trưởng, backend , Ai plan|
| Nguyễn Thị Thu Hoài | DevOps , Ai conf|
| Đào Xuân Hoà | Backend, nghiệp vụ , Ai data|
| Lê Việt Anh | Frontend , Ai data |

## Tài liệu

- [Hướng dẫn chạy và triển khai](docs/trien-khai.md)
- [Cách tắt/bật chat tự do AI trên EC2](docs/tat-bat-ai.md)
- [Tài liệu phần việc của Đào Xuân Hòa](docs/hoa-nhiem-vu.md)
