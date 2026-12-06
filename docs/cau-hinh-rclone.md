# Cấu hình rclone cho sao lưu

Script `scripts/cau-hinh-rclone.sh` tạo remote rclone tên `r2-sao-luu` trỏ tới bucket R2 `thehos-sao-luu`. `backup-mysql.sh` và `khoi-phuc-mysql.sh` dùng remote này. Script nằm trên nhánh `baseline` và có thể chưa có trên `main`.

## 1. Vì sao dùng token riêng

Khóa sao lưu **không** nằm trong `.env` của ứng dụng. Tạo token R2 riêng, chỉ có quyền trên bucket `thehos-sao-luu`. Nếu khóa ứng dụng bị lộ thì bản sao lưu vẫn an toàn, và ngược lại.

## 2. Cách chạy

Chạy trên EC2 bằng user `ubuntu`, truyền 3 giá trị qua biến môi trường:

```bash
R2_ACCOUNT_ID=<Account ID> \
R2_SAO_LUU_ACCESS_KEY=<Access Key ID sao lưu> \
R2_SAO_LUU_SECRET_KEY=<Secret sao lưu> \
  bash scripts/cau-hinh-rclone.sh
```

Thiếu một trong ba biến thì script dừng ngay với thông báo "Thiếu ...".

## 3. Script làm gì

1. Chạy `rclone config create r2-sao-luu s3` với `provider=Cloudflare`, `region=auto`, `no_check_bucket=true`, endpoint `https://<R2_ACCOUNT_ID>.r2.cloudflarestorage.com`.
2. `chmod 600` lên file cấu hình rclone (mặc định `~/.config/rclone/rclone.conf`), vì file chứa khóa.
3. Liệt kê nội dung bucket `thehos-sao-luu`. Thành công thì in `Remote r2-sao-luu dùng được.`

## 4. Kiểm tra sau khi chạy

```bash
rclone listremotes                 # có dòng r2-sao-luu:
rclone ls r2-sao-luu:thehos-sao-luu --max-depth 1
bash /opt/his/scripts/backup-mysql.sh      # chạy thử một lần
```

## 5. Lưu ý

- Đặt giá trị ở dòng lệnh thì chúng có thể nằm trong lịch sử shell. Có thể chạy `history -d` hoặc đặt biến bằng cách nhập tay trong phiên rồi `unset` sau khi xong.
- Không commit `rclone.conf` và không dán khóa vào chat hay tài liệu.
- Đổi hoặc thu hồi token trên Cloudflare thì chạy lại script với khóa mới.
- Remote mặc định mà `backup-mysql.sh` dùng là `r2-sao-luu:thehos-sao-luu`; đổi được bằng biến `HIS_BACKUP_REMOTE`.
