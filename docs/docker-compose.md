# Docker Compose của HIS

Hệ thống chạy đúng 3 container trong mạng `his-net`: `nginx`, `backend`, `mysql`. Project Compose tên `his`.

## 1. Các dịch vụ

| Dịch vụ | Image | Giới hạn RAM | Vai trò |
| --- | --- | --- | --- |
| `nginx` | `nginx:1.28-alpine` | 64 MB | Cổng 80 và 443, chuyển tiếp vào backend |
| `backend` | `ghcr.io/nangnguyen235/his-backend:latest` | 1 GB | Spring Boot, cổng 8080 trong mạng nội bộ |
| `mysql` | `mysql:8.0` | 512 MB | CSDL, dữ liệu ở volume `mysql_data` |

Thứ tự khởi động: `mysql` healthy, rồi `backend` healthy, rồi `nginx`.

## 2. Kiểm tra sức khỏe (healthcheck)

| Dịch vụ | Lệnh kiểm tra | Chu kỳ | Ghi chú |
| --- | --- | --- | --- |
| `nginx` | `wget http://127.0.0.1/nginx-health` | 30 giây | |
| `backend` | `curl -fs http://localhost:8080/health` | 15 giây | `start_period` 90 giây vì JVM khởi động chậm |
| `mysql` | `mysqladmin ping` | 10 giây | `start_period` 30 giây |

## 3. Cấu hình qua `.env`

Compose tự đọc `.env` cùng thư mục với `compose.yaml`. Mẫu ở `.env.example`; file `.env` thật bị `.gitignore` chặn, không bao giờ commit.

- Bắt buộc: `MYSQL_DATABASE`, `MYSQL_USER`, mật khẩu MySQL, `HIS_JWT_KEY`. Thiếu `HIS_JWT_KEY` thì `docker compose` dừng ngay với thông báo "Thiếu HIS_JWT_KEY trong .env".
- Có giá trị mặc định: `HIS_JWT_ISSUER` (`his-api`), `HIS_JWT_AUDIENCE` (`his-frontend`), `HIS_CORS_ALLOWED_ORIGINS`, `HIS_FRONTEND_URL`, `HIS_SWAGGER_ENABLED` (`false`), `SPRING_MAIL_PORT` (587).
- Để trống nếu chưa dùng: nhóm `HIS_R2_*` (lưu trữ file), `HIS_VNPAY_*` (thanh toán), `SPRING_MAIL_*` (gửi OTP), `HIS_SEED_ADMIN_*` (tài khoản Admin ban đầu).

Backend còn đặt `JAVA_TOOL_OPTIONS` giới hạn bộ nhớ (`MaxRAMPercentage=60`, `SerialGC`, thoát khi hết bộ nhớ) và `TZ=Asia/Ho_Chi_Minh`.

## 4. Hai chế độ chạy

| | Máy dev | EC2 |
| --- | --- | --- |
| Lệnh | `docker compose up -d --build` | `docker compose pull && docker compose up -d --remove-orphans` |
| File nạp | `compose.yaml` + `compose.override.yaml` (tự động) | Chỉ `compose.yaml` |
| Backend | Build từ `./backend`, image `his-backend:dev` | Kéo image từ GHCR |
| NGINX | Cấu hình `nginx/dev/` (chỉ cổng 80) | Cấu hình `nginx/conf.d/` (có TLS) |
| Swagger | Bật | Tắt theo mặc định |
| MySQL | Mở `127.0.0.1:3317` để chạy backend từ IDE | Không mở cổng ra ngoài |

`compose.override.yaml` không được copy lên EC2.

## 5. Image backend (`backend/Dockerfile`)

Build 2 giai đoạn:
1. **build**: `eclipse-temurin:21-jdk`, chạy `./mvnw -B -q -DskipTests package` (test đã chạy ở CI vì Testcontainers không chạy được trong `docker build`), rồi tách layer bằng `-Djarmode=tools extract --layers`.
2. **chạy**: `eclipse-temurin:21-jre`, cài `curl` cho healthcheck, chạy bằng user hệ thống `his` (không phải root), `JarLauncher`, cổng 8080.

Các layer thư viện ít đổi nằm dưới, mã nguồn nằm trên cùng, nên image chỉ đổi ít khi sửa code. `.dockerignore` giữ context build gọn.

## 6. Lệnh hay dùng

```bash
docker compose ps                       # trạng thái và health
docker compose logs -f backend          # xem log backend, Ctrl+C để thoát
docker compose up -d --build backend    # build lại chỉ backend (máy dev)
docker compose down                     # tắt, GIỮ dữ liệu MySQL
docker compose down -v                  # tắt và XÓA volume dữ liệu (chỉ máy dev)
```

Không chạy `down -v` trên EC2.
