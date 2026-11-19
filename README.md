# TheHos — Hệ thống quản lý bệnh viện tích hợp AI (HIS)

Đồ án Nhóm 6, học phần 608819 — ĐH Xây dựng Hà Nội. Khám **ngoại trú**:
- bệnh nhân đặt khám trực tuyến, thanh toán VNPAY;
- điều dưỡng tiếp nhận, gọi số;
- bác sĩ khám, chỉ định xét nghiệm, kê đơn.

Có thêm 2 tính năng AI: **chatbot tư vấn & đặt khám** cho bệnh nhân, **Voice-to-EMR** cho bác sĩ.

Nghiệp vụ ngoại trú được phân tích từ các hệ thống đặt khám bệnh viện hiện có; toàn bộ mã nguồn do nhóm tự viết.

| Phần | Công nghệ |
| --- | --- |
| Backend | Java 21 + Spring Boot 4.1 + Spring Modulith, Maven đa module — Modular Monolith + Clean Architecture (6 module × 4 tầng + Contracts), Spring Data JPA + Flyway + MySQL 8 |
| Frontend | React + Vite + TypeScript + MUI, triển khai trên Cloudflare Pages |
| Hạ tầng | Docker Compose (nginx, backend, mysql) trên Amazon EC2, Cloudflare DNS/SSL/R2, GitHub Actions + GHCR |

## Cấu trúc

```text
backend/                          Toàn bộ backend Java: pom.xml, mvnw, Dockerfile
  shared/his-shared-kernel        Abstraction dùng chung (BaseEntity, lỗi nghiệp vụ, IStorageService, IEmailService)
  shared/his-shared-infra         Cài đặt hạ tầng: Cloudflare R2, SMTP, JWT
  shared/his-shared-web           Spring Security, xử lý lỗi tập trung (ProblemDetail)
  modules/<module>/               nguoi-dung, danh-muc, lich-kham, ho-so-benh-an, vien-phi, tro-ly-ai
    his-<module>-contracts        Interface hỏi/lệnh + sự kiện cho module khác
    his-<module>                  entity · services · repository · controller + Flyway của module
  his-app/                        Ứng dụng Spring Boot, ModularityTests (Spring Modulith), KienTrucTests (ArchUnit)
frontend/                         Giao diện web TheHos
nginx/  compose.yaml  scripts/  docs/  .github/workflows/
```

## Chạy nhanh

```bash
cp .env.example .env               # sửa mật khẩu, HIS_JWT_KEY, HIS_SEED_ADMIN_* (không commit .env)
docker compose up -d --build       # http://localhost/health, http://localhost/swagger-ui.html
cd frontend && npm ci && npm run dev   # http://localhost:5173
cd backend && ./mvnw -B verify     # cần Docker (Testcontainers); gồm test kiến trúc chặn tham chiếu chéo module
```

Đã chạy trước đó (giữ `.env` và dữ liệu cũ): `git pull` → `docker compose up -d --build` → `cd frontend && npm run dev`. Chi tiết ở Phần A2 của [docs/trien-khai.md](docs/trien-khai.md).

Triển khai lên Cloudflare + EC2: xem [docs/trien-khai.md](docs/trien-khai.md).

## Thành viên

| Thành viên | Vai trò |
| --- | --- |
| Nguyễn Minh Năng | Nhóm trưởng, backend |
| Nguyễn Thị Thu Hoài | DevOps |
| Đào Xuân Hoà | Backend, nghiệp vụ |
| Lê Việt Anh | Frontend |
