# Biến môi trường (`.env`)

Mẫu nằm ở `.env.example`. File `.env` thật nằm cạnh `compose.yaml` (máy dev: gốc repo; EC2: `/opt/his/.env`, `chmod 600`) và **không bao giờ commit**. `compose.yaml` đọc `.env` rồi chuyển từng biến vào container `backend`.

> Lưu ý đồng bộ: `compose.yaml` dùng tên biến dạng `HIS_*` và `SPRING_*`. Bản `.env.example` trên nhánh `baseline` dùng đúng tên này. Bản cũ dạng .NET (`Jwt__Key`, `Smtp__Host`, ...) không còn được compose đọc; nếu `.env` của bạn còn tên cũ thì phải đổi tên.

## 1. MySQL

| Biến | Ý nghĩa | Ghi chú |
| --- | --- | --- |
| `MYSQL_ROOT_PASSWORD` | Mật khẩu root của MySQL | Chỉ dùng chữ và số |
| `MYSQL_DATABASE` | Tên CSDL (mẫu: `his`) | Backend nối vào CSDL này |
| `MYSQL_USER` | Tài khoản ứng dụng (mẫu: `his`) | |
| `MYSQL_PASSWORD` | Mật khẩu tài khoản ứng dụng | Chỉ dùng chữ và số, vì được ghép vào chuỗi kết nối trong `compose.yaml` |

MySQL chỉ đọc các biến này ở lần khởi tạo đầu. Đổi mật khẩu trong `.env` sau đó không đổi mật khẩu trong CSDL; backend sẽ báo `Access denied`.

## 2. JWT

| Biến | Ý nghĩa | Mặc định trong compose |
| --- | --- | --- |
| `HIS_JWT_KEY` | Khóa ký token, chuỗi ngẫu nhiên từ 32 ký tự. Sinh bằng `openssl rand -base64 48` | **Bắt buộc**; thiếu thì `docker compose` dừng với thông báo "Thiếu HIS_JWT_KEY trong .env" |
| `HIS_JWT_ISSUER` | Giá trị `iss` của token | `his-api` |
| `HIS_JWT_AUDIENCE` | Giá trị `aud` của token | `his-frontend` |

## 3. Tài khoản Admin ban đầu

Chỉ dùng khi CSDL chưa có Admin; backend tự tạo khi khởi động.

| Biến | Ý nghĩa |
| --- | --- |
| `HIS_SEED_ADMIN_EMAIL` | Email đăng nhập của Admin |
| `HIS_SEED_ADMIN_SO_DIEN_THOAI` | Số điện thoại của Admin |
| `HIS_SEED_ADMIN_MAT_KHAU` | Mật khẩu của Admin |

Để trống thì không tạo Admin.

## 4. Frontend, CORS, Swagger

| Biến | Ý nghĩa | Mặc định trong compose |
| --- | --- | --- |
| `HIS_FRONTEND_URL` | Địa chỉ frontend, dùng khi backend cần dựng liên kết | `https://nangnguyen.me` |
| `HIS_CORS_ALLOWED_ORIGINS` | Origin được phép gọi API. Sai thì trình duyệt báo lỗi CORS | `https://nangnguyen.me` |
| `HIS_SWAGGER_ENABLED` | Bật giao diện Swagger | `false` |

Ở máy dev, `compose.override.yaml` tự đặt Swagger bật và CORS cho `http://localhost:5173`.

## 5. Cloudflare R2 (lưu file)

| Biến | Ý nghĩa |
| --- | --- |
| `HIS_R2_ENDPOINT` | Địa chỉ S3 của R2 |
| `HIS_R2_ACCESS_KEY` | Access key |
| `HIS_R2_SECRET_KEY` | Secret key |
| `HIS_R2_BUCKET` | Tên bucket (máy dev dùng bucket dev, EC2 dùng bucket prod) |

Chưa có khóa thì để trống. Token R2 này khác token sao lưu (xem `docs/sao-luu-khoi-phuc.md`).

## 6. VNPAY sandbox

| Biến | Ý nghĩa | Mặc định trong compose |
| --- | --- | --- |
| `HIS_VNPAY_TMN_CODE` | Mã merchant | trống |
| `HIS_VNPAY_HASH_SECRET` | Khóa băm | trống |
| `HIS_VNPAY_PAY_URL` | Địa chỉ cổng thanh toán | `https://sandbox.vnpayment.vn/paymentv2/vpcpay.html` |
| `HIS_VNPAY_RETURN_URL` | Trang kết quả sau khi thanh toán | `https://nangnguyen.me/thanh-toan/ket-qua` |

Dùng tài khoản merchant sandbox của nhóm, không dùng khóa lấy từ repo của dự án khác.

## 7. Gửi email (Gmail SMTP)

| Biến | Ý nghĩa | Mặc định trong compose |
| --- | --- | --- |
| `SPRING_MAIL_HOST` | Máy chủ SMTP | trống |
| `SPRING_MAIL_PORT` | Cổng SMTP | `587` |
| `SPRING_MAIL_USERNAME` | Gmail của nhóm | trống |
| `SPRING_MAIL_PASSWORD` | App Password 16 ký tự của Gmail (cần bật xác minh 2 bước) | trống |

Thiếu các biến này thì backend không gửi được email OTP.

## 8. Nhóm biến trợ lý AI (`HIS_AI_*`)

`.env.example` trên `baseline` có thêm `HIS_AI_MODEL_URL`, `HIS_AI_CHAT_TU_DO`, `HIS_AI_KHOA_MAC_DINH`, `HIS_AI_TEP_MO_HINH`. `compose.yaml` hiện tại chỉ có 3 container (nginx, backend, mysql) và **không truyền** các biến này vào backend, nên chưa có tác dụng ở bản này.

## 9. Kiểm tra `.env` còn thiếu dòng nào

```bash
diff <(grep -oE '^[A-Za-z0-9_]+=' .env.example | sort) <(grep -oE '^[A-Za-z0-9_]+=' .env | sort)
```

Dòng bắt đầu bằng `<` là biến có trong mẫu mà `.env` chưa có.
