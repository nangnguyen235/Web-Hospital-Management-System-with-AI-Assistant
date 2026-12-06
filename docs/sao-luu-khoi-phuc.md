# Sao lưu và khôi phục MySQL

Có hai script trong `scripts/`: `backup-mysql.sh` và `khoi-phuc-mysql.sh`. Cả hai chạy trên EC2, trong `/opt/his`, và đọc thông tin kết nối từ `/opt/his/.env`.

## 1. Sao lưu hằng đêm

`scripts/backup-mysql.sh` được `scripts/setup-ec2.sh` cài vào crontab của user `ubuntu`:

```
0 2 * * * bash /opt/his/scripts/backup-mysql.sh >> /var/backups/his/backup.log 2>&1
```

Giờ chạy là 02:00 theo giờ Việt Nam (máy chủ đặt múi giờ `Asia/Ho_Chi_Minh`).

Các bước script làm:
1. Đọc `MYSQL_DATABASE` và mật khẩu root từ `.env`. Mật khẩu không nằm trong crontab hay trong dòng lệnh, mà truyền qua biến môi trường `MYSQL_PWD` cho tiến trình `mysqldump`.
2. Chạy `mysqldump --single-transaction --routines --events` trong container `mysql`, nén thành `/var/backups/his/his-<YYYYMMDD>.sql.gz`.
3. **Kiểm tra file**: `gzip -t` phải qua và 100 KB đầu phải có ít nhất 10 câu `CREATE TABLE`. Không đạt thì xóa file hỏng, in lỗi, thoát mã 1, **không** đẩy lên R2 và **không** xóa bản cũ.
4. Đẩy file lên bucket R2 bằng `rclone copy` (remote mặc định `r2-sao-luu:thehos-sao-luu`, đổi được qua biến `HIS_BACKUP_REMOTE`).
5. Giữ 7 bản mới nhất ở máy và trên R2; bản cũ hơn 8 ngày bị xóa.

Xem kết quả: `tail /var/backups/his/backup.log`. Dòng cuối thành công có dạng `Xong: his-<ngày>.sql.gz`.

## 2. Cấu hình rclone

Dùng token R2 **riêng cho sao lưu**, chỉ có quyền trên bucket sao lưu (không dùng token của ứng dụng). Chạy `scripts/cau-hinh-rclone.sh` một lần, truyền thông tin qua biến môi trường để không lộ trong lịch sử lệnh của file:

```bash
R2_ACCOUNT_ID=... R2_SAO_LUU_ACCESS_KEY=... R2_SAO_LUU_SECRET_KEY=... \
  bash /opt/his/scripts/cau-hinh-rclone.sh
bash /opt/his/scripts/backup-mysql.sh      # chạy thử
crontab -l                                 # phải thấy dòng 0 2 * * *
```

Cấu hình lưu ở `~/.config/rclone/rclone.conf` trên máy chủ, ngoài repo.

## 3. Khôi phục

`scripts/khoi-phuc-mysql.sh <tên-file> [tên-CSDL-thử]`

File không có ở `/var/backups/his` thì script tải từ R2. Luôn kiểm `gzip -t` trước.

**Khôi phục thử, không đụng dữ liệu thật** (nên làm ít nhất một lần trước buổi bảo vệ):

```bash
cd /opt/his
bash scripts/khoi-phuc-mysql.sh his-20261201.sql.gz his_thu
```

Script tạo CSDL `his_thu`, đổi tên CSDL trong nội dung dump rồi nạp vào đó, và in số bảng. Đúng khi số bảng lớn hơn hoặc bằng 25.

**Khôi phục đè dữ liệu thật** (khi sự cố):

```bash
cd /opt/his
bash scripts/khoi-phuc-mysql.sh his-20261201.sql.gz
```

Script hỏi xác nhận, phải gõ đúng `dong y` mới chạy. Bước này **ghi đè** CSDL đang chạy, nên cân nhắc sao lưu thêm một bản trước.

## 4. Dọn CSDL thử

Sau khi kiểm xong có thể xóa CSDL tạm:

```bash
cd /opt/his
MAT_KHAU="$(grep -E '^MYSQL_ROOT_PASSWORD=' .env | head -n1 | cut -d= -f2-)"
docker compose exec -T -e MYSQL_PWD="$MAT_KHAU" mysql mysql -uroot -e 'DROP DATABASE his_thu'
unset MAT_KHAU
```

## 5. Lưu ý

- Bản sao lưu chứa dữ liệu bệnh nhân. Không tải về máy cá nhân hay gửi qua chat.
- Không chạy `docker compose down -v` trên EC2: lệnh này xóa volume `mysql_data`.
- Nên thử khôi phục định kỳ; một bản sao lưu chưa từng khôi phục thử chưa chắc dùng được.
