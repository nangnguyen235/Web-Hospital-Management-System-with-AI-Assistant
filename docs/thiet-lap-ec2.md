# Thiết lập máy chủ EC2

Tài liệu giải thích script `scripts/setup-ec2.sh`, dùng để cài máy Ubuntu 24.04 chạy HIS. Script chạy lại nhiều lần vẫn an toàn.

## 1. Cách chạy

```bash
scp scripts/setup-ec2.sh ubuntu@<IP>:~     # hoặc chép nội dung vào máy chủ
ssh ubuntu@<IP>
sudo bash setup-ec2.sh
```

Phải chạy bằng `sudo`; không thì script thoát với hướng dẫn. Xong thì đăng xuất rồi SSH lại để dùng `docker` không cần `sudo`.

## 2. Sáu bước script làm

| Bước | Nội dung | Lý do |
| --- | --- | --- |
| 1 | Cài Docker Engine và compose plugin; thêm user vào nhóm `docker`; đặt xoay vòng log `json-file` tối đa 10 MB x 3 file | Log mặc định không giới hạn, dễ đầy ổ EBS |
| 2 | Tạo swap 2 GB (`/swapfile`), `vm.swappiness=10` | Máy `t3.small` chỉ có 2 GiB RAM để chạy cả JVM và MySQL |
| 3 | Cài `chrony` với Amazon Time Sync (`169.254.169.123`), đặt múi giờ `Asia/Ho_Chi_Minh` | Cron sao lưu 02:00 chạy đúng giờ Việt Nam, đồng hồ chính xác |
| 4 | Cài `rclone` | Đẩy file sao lưu lên R2 |
| 5 | Tạo `/opt/his`, `/opt/his/nginx/conf.d`, `/opt/his/scripts`, `/var/backups/his`; `/opt/his/nginx/certs` quyền 700; thêm cron sao lưu 02:00 | Cấu trúc thư mục mà workflow deploy và script sao lưu mong đợi |
| 6 | SSH chỉ nhận khóa, tắt mật khẩu và đăng nhập root, ghi vào `/etc/ssh/sshd_config.d/00-his.conf`, kiểm `sshd -t` rồi reload | Giảm rủi ro bị dò mật khẩu |

Tên file cấu hình SSH bắt đầu bằng `00-` vì `sshd` lấy giá trị đầu tiên đọc được, nên phải đứng trước `50-cloud-init.conf` của Ubuntu.

## 3. Kiểm tra sau khi chạy

```bash
free -m                    # dòng Swap khoảng 2047
chronyc sources -v         # có dòng ^* 169.254.169.123
docker compose version
crontab -l                 # có dòng 0 2 * * * ... backup-mysql.sh
ls -ld /opt/his/nginx/certs   # drwx------
```

## 4. Việc làm tay sau script

Script không đụng tới các thứ chứa bí mật; phải làm tay:

1. Tạo `/opt/his/.env` (quyền `chmod 600`) từ `.env.example`, điền mật khẩu và khóa thật.
2. Đặt chứng chỉ Origin CA vào `/opt/his/nginx/certs/` (`origin.pem`, `origin.key`).
3. Cấu hình rclone cho sao lưu (xem `docs/sao-luu-khoi-phuc.md`).
4. Mở cổng 80 và 443 ở Security Group của EC2; giới hạn cổng 22 theo IP của nhóm nếu được.
5. Thêm secret `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY` vào GitHub (xem `docs/ci-cd.md`).

Sau đó lần deploy đầu tiên từ nhánh `baseline` sẽ copy `compose.yaml`, `nginx/conf.d` và script sao lưu lên `/opt/his`.

## 5. Khi đổi IP máy chủ

1. Sửa secret `EC2_HOST` trên GitHub.
2. Sửa bản ghi DNS `api` trên Cloudflare.
3. Chạy lại workflow Deploy.
