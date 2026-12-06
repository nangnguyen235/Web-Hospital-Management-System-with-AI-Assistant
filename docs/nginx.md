# Cấu hình NGINX

File chính: `nginx/conf.d/api.conf` (EC2). Bản dev: `nginx/dev/api.conf`.

## 1. Luồng request trên EC2

```
Trình duyệt -> Cloudflare (SSL Full Strict) -> NGINX :443 (chứng chỉ Origin CA) -> backend:8080
```

Frontend không đi qua NGINX này; nó nằm trên Cloudflare Pages. NGINX chỉ phục vụ `api.nangnguyen.me`.

## 2. Ba khối `server`

| Khối | Cổng | Việc |
| --- | --- | --- |
| Mặc định cổng 80 | 80 | `/nginx-health` trả `ok` (cho healthcheck), mọi đường dẫn khác chuyển 301 sang HTTPS |
| Mặc định cổng 443 | 443 | Host lạ, ví dụ quét thẳng IP: trả mã 444, đóng kết nối, không lộ backend |
| `api.nangnguyen.me` | 443 | Chuyển tiếp vào backend |

## 3. Các điểm đáng chú ý

- **Phân giải lại tên mỗi 10 giây** (`resolver 127.0.0.11 valid=10s`) và đặt `proxy_pass` qua biến `$backend`. Nhờ vậy khi deploy tạo container backend mới (IP mới), NGINX không trả 502.
- **IP thật của người dùng**: tin cậy các dải IP của Cloudflare qua `set_real_ip_from` và đọc header `CF-Connecting-IP`. Danh sách lấy từ https://www.cloudflare.com/ips-v4 vào ngày 2026-11-11; Cloudflare có thể thêm dải mới nên cần đối chiếu định kỳ.
- **TLS**: chỉ TLSv1.2 và TLSv1.3; chứng chỉ `origin.pem`, khóa `origin.key` mount từ `nginx/certs/` (chỉ đọc, không nằm trong repo).
- **Kích thước body** tối đa 25 MB, đủ cho ghi âm Voice-to-EMR (20 MB) và kết quả xét nghiệm (10 MB).
- **Header bảo mật**: `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, `server_tokens off`.
- **Nén gzip** cho `application/json`, `application/problem+json`, `text/plain`.
- **Timeout đọc** từ backend 120 giây.
- **HTTP/1.1 + `Connection ""`** khi proxy để giữ kết nối.

## 4. Sau khi sửa cấu hình

File `nginx/conf.d` được workflow deploy copy lên `/opt/his/nginx/conf.d`. Vì image nginx không đổi nên `up -d` không tạo lại container; workflow chạy thêm `docker compose restart nginx` để nạp cấu hình mới. Trên EC2 làm tay thì chạy:

```bash
cd /opt/his
docker compose exec nginx nginx -t      # kiểm cú pháp trước
docker compose restart nginx
```

## 5. Lỗi thường gặp

| Mã | Nguyên nhân | Kiểm tra |
| --- | --- | --- |
| 502 | Backend chưa lên hoặc đang khởi động lại | `docker compose logs --tail 100 backend` |
| 521 (Cloudflare) | NGINX hoặc cổng 443 không tới được | `docker compose ps`; Security Group đã mở 443 |
| 526 (Cloudflare) | Chứng chỉ Origin CA thiếu hoặc sai | Kiểm tra `/opt/his/nginx/certs/` |
| NGINX `unhealthy` ở máy dev sau khi đổi tên thư mục | Container cũ trỏ thư mục cũ | `docker compose up -d --build` ở thư mục mới |
