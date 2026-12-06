# Tài liệu phần việc của Đào Xuân Hòa — Nhóm 6

## 1. Phạm vi và nguồn đối chiếu

Thành viên: **Đào Xuân Hòa**, MSSV **0207968**, tài khoản GitHub **Hoacarry1310**.
Theo `nhiemvuthanhvien.md`, Hòa phụ trách backend AI ở giai đoạn AI; gói bàn giao hiện tại phân công 19 task frontend: **075–085 và 090–097**.

Tài liệu này giải thích mã trong `goi-cho-thanh-vien.zip`, phục vụ đọc code, phối hợp tích hợp và chuẩn bị vấn đáp. Các đường dẫn dưới đây được tính từ gốc repository sau khi tích hợp task. Chúng không phải danh sách tính năng đã hoàn thành trên `main`.

Nguồn được đối chiếu ngày **06/12/2026**:

- Bảng phân công `nhiemvuthanhvien.md` và mã trong `code-theo-task/` của ZIP.
- Bảng phân công ghi mốc sinh dữ liệu `baseline@9c55f89`, so với `origin/main@86d6700`.
- Repository thực tế được kiểm tra tại `main@6c4b5a34ca84b9c8c7663799a67dc4f00515d614`.
- Đối chiếu 33 file của Hòa, bỏ qua khác biệt xuống dòng CRLF/LF: **29 file chưa có**, **4 file khác nội dung**, **0 file trùng hoàn toàn**. Bốn file khác là `danhMuc.ts`, `lichKham.ts`, `nguoiDung.ts`, `thongKe.ts` trong `frontend/src/services/`.

| Task | Vị trí trong `frontend/src/` | Số file | Nội dung cần nắm |
| --- | --- | ---: | --- |
| 075 | `services/danhMuc.ts` | 1 | Danh mục và kiểu kết quả phân trang |
| 076 | `services/hoSoBenhAn.ts` | 1 | Bệnh án, xét nghiệm, đơn thuốc, nhắc thuốc |
| 077 | `services/lichKham.ts` | 1 | Lịch khám, đặt khám, phiếu và gọi số |
| 078 | `services/nguoiDung.ts` | 1 | Xác thực, hồ sơ, bác sĩ và tài khoản |
| 079 | `services/thongKe.ts`, `services/vienPhi.ts` | 2 | Thống kê và giao dịch viện phí |
| 080 | `hooks/useDanhSachPhanTrang.ts` | 1 | Tìm kiếm, phân trang, tải lại |
| 081 | `components/General/`: `BangDonThuoc.tsx`, `BangHoSo.tsx`, `BangLich.tsx` | 3 | Các bảng hiển thị dùng chung |
| 082 | `components/General/`: `BangQuanLy.tsx`, `BangXetNghiem.tsx` | 2 | Bảng quản lý và kết quả xét nghiệm |
| 083 | `components/General/`: `ChipDaXoa.tsx`, `ChonHoSo.tsx`, `ChonPhong.tsx` | 3 | Trạng thái xóa mềm và bộ chọn |
| 084 | `components/General/`: `DanhSachBacSi.tsx`, `DialogHoSo.tsx` | 2 | Tìm bác sĩ và biểu mẫu hồ sơ |
| 085 | `components/General/`: `DialogOtp.tsx`, `QrThanhToan.tsx` | 2 | Nhập OTP và theo dõi thanh toán |
| 090 | `pages/benh-nhan/`: `BuocDatKham.tsx`, `ChonBacSiPage.tsx`, `ChonHoSoPage.tsx`, `ChonNgayPage.tsx` | 4 | Các bước chọn hồ sơ, bác sĩ, khung giờ |
| 091 | `pages/benh-nhan/HoSoPage.tsx` | 1 | Quản lý hồ sơ bệnh nhân |
| 092 | `pages/benh-nhan/LichSuKhamPage.tsx` | 1 | Lịch sử khám, bệnh án và đánh giá |
| 093 | `pages/benh-nhan/NhacThuocPage.tsx` | 1 | Lịch nhắc và xác nhận uống thuốc |
| 094 | `pages/benh-nhan/`: `PhieuKhamPage.tsx`, `ThongBaoPage.tsx` | 2 | Phiếu khám và thông báo |
| 095 | `pages/benh-nhan/TimLaiHoSoPage.tsx` | 1 | Tìm lại và liên kết hồ sơ qua OTP |
| 096 | `pages/benh-nhan/`: `XacNhanPage.tsx`, `XetNghiemPage.tsx` | 2 | Xác nhận đặt khám, tra cứu xét nghiệm |
| 097 | `pages/benh-nhan/`: `datKham.ts`, `datKham.test.ts` | 2 | Trạng thái đặt khám và kiểm thử |

Các phần 2–10 mô tả phiên bản trong ZIP. Khi tích hợp, cần đối chiếu lại hợp đồng API, dependency và router trên nhánh mới nhất; commit tài liệu không thay thế commit triển khai chức năng.
