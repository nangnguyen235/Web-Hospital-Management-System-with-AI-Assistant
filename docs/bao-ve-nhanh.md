# Bảo vệ nhánh bằng ruleset GitHub

Script `scripts/bao-ve-nhanh.sh` đặt ruleset cho hai nhánh `baseline` và `main`. Script nằm trên nhánh `baseline` và có thể chưa có trên `main`.

## 1. Điều kiện chạy

- Đã đăng nhập `gh` (`gh auth status`).
- Có quyền **admin** của repo.
- Chạy lại nhiều lần vẫn an toàn: ruleset đã có thì cập nhật, chưa có thì tạo.

```bash
bash scripts/bao-ve-nhanh.sh                 # repo hiện tại
bash scripts/bao-ve-nhanh.sh owner/repo      # chỉ định repo
```

## 2. Quy tắc áp dụng

| Quy tắc | `baseline` (bản triển khai) | `main` (thành viên đưa code theo task) |
| --- | --- | --- |
| Chặn xóa nhánh | Có | Có |
| Chặn force-push | Có | Có |
| Bắt buộc Pull Request | Có | Có |
| Số approval | 1 | 1 |
| Hủy approval khi có commit mới | Có | Có |
| Bắt buộc CI xanh | **Có**: job Backend và job Frontend | **Không** |

Lý do `main` không bắt buộc CI xanh: khi mới ghép một phần task, build chưa đủ module nên CI đỏ là bình thường. CI vẫn chạy cho mọi Pull Request để xem kết quả.

Hai check bắt buộc trên `baseline` có tên:
- `Backend (Maven verify — unit, Modulith, ArchUnit, Testcontainers)`
- `Frontend (lint + test + build)`

Đổi tên job trong `ci.yml` thì phải sửa tên tương ứng trong script, nếu không `baseline` sẽ chờ một check không bao giờ xuất hiện.

## 3. Ai được bypass

Chỉ vai trò Admin của repo (nhóm trưởng), dùng khi dựng nhánh lần đầu. Thành viên thường không push thẳng vào `main` hay `baseline` được; phải mở Pull Request và được 1 người approve.

## 4. Ý nghĩa với thành viên

1. Push nhánh riêng, mở Pull Request vào `main`.
2. CI tự chạy; đỏ trên `main` không chặn merge nhưng nên đọc log để biết nguyên nhân.
3. Cần 1 approval (từ nhóm trưởng) rồi mới Merge.
4. Có commit mới sau khi được approve thì approval bị hủy, phải xin lại.

## 5. Xem ruleset hiện có

Cuối script in danh sách ruleset. Xem thêm trên GitHub: Settings > Rules. Nếu có ruleset cũ cùng áp dụng cho nhánh `main` thì cần xem lại để hai bộ quy tắc không chồng nhau.
