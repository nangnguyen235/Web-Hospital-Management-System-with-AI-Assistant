# Tài liệu Frontend: Khu vực Bệnh nhân và Đặt khám

Tài liệu mô tả quy trình đặt khám 4 bước, quản lý hồ sơ, lịch sử khám, xét nghiệm, nhắc uống thuốc và thông báo của bệnh nhân, tương ứng với các task `090`–`097`.

## 1. Trạng thái tạm & quy tắc đặt khám (`datKham.ts`, `datKham.test.ts`, `BuocDatKham.tsx` — tasks 090, 097)

- **`datKham.ts`:**
  - Lưu trữ đơn đặt khám tạm `DonDatKham` (`hoSoId`, `hoTen`, `bacSi`, `chon: KhungDaChon[]`) trong `sessionStorage` theo khóa `thehos_dat_kham` (`docDon`, `ghiDon`, `xoaDon`, có `try/catch` dự phòng khi trình duyệt chặn storage).
  - Hằng số nghiệp vụ: `TOI_DA_KHUNG = 3`, `PHI_DAT_KHAM = 15000` (15.000đ phí tiện ích).
  - Hàm `themKhung(don, k)` thực thi **BR-09**: nếu đã chọn khung thuộc cùng `khoaId`, khung mới sẽ **thay thế** khung cũ của khoa đó; nếu đã đủ 3 khoa khác nhau và chọn thêm khoa thứ 4 sẽ trả về thông báo lỗi.
- **`datKham.test.ts`:** Bộ test Vitest kiểm chứng 2 ca của **BR-09**: chọn khung cùng khoa thay thế khung cũ và từ chối khung ở khoa thứ tư.
- **`BuocDatKham.tsx`:** Khung `Stepper` 4 bước dùng chung cho luồng đặt khám (`Chọn hồ sơ` → `Chọn bác sĩ` → `Chọn ngày, giờ` → `Xác nhận, thanh toán`).

## 2. Luồng đặt khám 4 bước (tasks 090, 096)

1. **`ChonHoSoPage.tsx` (Bước 1 — FR-BN-08):** Tải `nguoiDungApi.hoSo()` dưới dạng các thẻ. Khi đổi sang hồ sơ khác (`cu.hoSoId !== h.id`), xóa mảng khung giờ đã chọn (`chon: []`) để tránh đặt nhầm cho hồ sơ cũ. Nếu trước đó đã chọn sẵn bác sĩ (từ trang `/tim-bac-si`), đi thẳng tới `/dat-kham/chon-ngay`, ngược lại tới `/dat-kham/chon-bac-si`.
2. **`ChonBacSiPage.tsx` (Bước 2 — FR-BN-07, 08):** Dùng `DanhSachBacSi` với nút `"Chọn bác sĩ"`, lưu `bacSi` và chuyển sang `/dat-kham/chon-ngay`.
3. **`ChonNgayPage.tsx` (Bước 3 — FR-BN-08, FR-HT-01):** Tự chuyển hướng về bước 1/2 nếu thiếu `hoSoId` hoặc `bacSi`. Tải lịch bác sĩ trong 30 ngày kể từ hôm nay (`lichKhamApi.lichCuaBacSi`). Cho phép chọn ngày có lịch và chọn khung giờ còn chỗ (`!k.daQua && k.conCho > 0`), gọi `themKhung` rồi chuyển sang `/dat-kham/xac-nhan`.
4. **`XacNhanPage.tsx` (Bước 4 — FR-BN-08, BR-09, BR-10):**
   - Hiển thị danh sách khung đã chọn, cho phép xóa từng khung hoặc bấm **+ Thêm chuyên khoa khác** (khi `< 3` khung) để quay lại `/dat-kham/chon-bac-si`.
   - Tính tổng tiền khám + phí tiện ích `15.000 đ` (0đ nếu chưa chọn khung nào).
   - Hiển thị cảnh báo phiếu đã thanh toán **không thể hủy và không được hoàn tiền**, chỗ được giữ 15 phút để thanh toán qua VNPAY; yêu cầu tích `Checkbox` **"Tôi đã đọc và đồng ý"** trước khi bấm **Thanh toán VNPAY**.
   - Gọi `lichKhamApi.datKham(hoSoId, khungIds)`, xóa giỏ tạm (`xoaDon()`) và chuyển hướng trình duyệt sang `kq.urlThanhToan`.

## 3. Hồ sơ bệnh nhân và tìm lại hồ sơ (tasks 091, 095)

- **`HoSoPage.tsx` (FR-BN-05, BR-03):**
  - Giới hạn tối đa `10` hồ sơ trên một tài khoản (`TOI_DA = 10`); vô hiệu hóa nút **Thêm hồ sơ** khi đạt giới hạn.
  - Hỗ trợ thêm/sửa qua `DialogHoSo`, xóa mềm qua `DialogConfirm` (giữ lại lịch sử khám, cho phép tìm lại bằng OTP), và nút **Đặt khám** nhanh cho từng hồ sơ.
- **`TimLaiHoSoPage.tsx` (FR-BN-06, BR-03):**
  - Cho phép tìm hồ sơ đã mất liên kết theo **Mã bệnh nhân** hoặc **Họ tên + năm sinh + giới tính** (`nguoiDungApi.timLaiHoSo`).
  - Nếu hồ sơ có email (`h.coEmail`), gửi OTP về email che của hồ sơ (`guiOtpTimLai`) và xác nhận bằng `DialogOtp` (`xacNhanTimLai`) để gắn lại vào tài khoản hiện tại. Nếu hồ sơ chưa có email, hướng dẫn nhờ điều dưỡng bổ sung khi đến viện.

## 4. Phiếu khám, Lịch sử khám và Xét nghiệm (tasks 092, 094, 096)

- **`PhieuKhamPage.tsx` (FR-BN-09, FR-BN-10, BR-15, NFR-01):**
  - Chọn hồ sơ qua `ChonHoSo`, tự động polling `lichKhamApi.phieuCuaHoSo(hoSo.id)` mỗi **5 giây**.
  - Với phiếu khám diễn ra trong ngày hôm nay và không ở trạng thái `HET_HAN` / `CHO_THANH_TOAN`, hiển thị số đang gọi hiện tại, số lượt còn lại tới lượt (`soThuTu - soDangGoi`) và liên kết mở màn hình chờ `/man-hinh-so/:lichKhamId` ở tab mới.
- **`LichSuKhamPage.tsx` (FR-BN-11, FR-BN-14, BR-20):**
  - Chọn hồ sơ → xem danh sách bệnh án qua `hoSoBenhAnApi.lichSu(hoSo.id)`.
  - Mở hộp thoại chi tiết bệnh án (`benhAnCuaToi`) gồm triệu chứng, chẩn đoán, ngày tái khám, bảng xét nghiệm (`BangXetNghiem` kèm nút **Thanh toán** VNPAY cho xét nghiệm chưa trả) và đơn thuốc (`BangDonThuoc`).
  - Nếu bệnh án ở trạng thái `DA_KHAM` và `!ba.daDanhGia`, cho phép đánh giá bác sĩ 1–5 sao kèm nhận xét (`hoSoBenhAnApi.danhGia`, chỉ gửi 1 lần, không sửa sau khi gửi).
- **`XetNghiemPage.tsx` (FR-BN-12, FR-BN-13):**
  - Tra cứu xét nghiệm theo mã (`hoSoBenhAnApi.traMa`), xem trạng thái/kết quả/file PDF hoặc ảnh (`BangXetNghiem`), và thanh toán VNPAY nếu chưa thanh toán (`hoSoBenhAnApi.thanhToan`).

## 5. Nhắc uống thuốc và Thông báo (tasks 093, 094)

- **`NhacThuocPage.tsx` (FR-BN-15, FR-HT-08, BR-21):**
  - Gồm 3 tab: **Đến giờ uống** (`lanNhacDenGio`), **Theo ngày** (`lanNhacTheoNgay`), và **Thuốc đang nhắc** (`nhacThuoc(hoSo.id)`).
  - Trên mỗi lần uống (`TheLanNhac`), hỗ trợ xác nhận `DA_NHAN`, `DA_UONG`, `BO_QUA` (`xacNhanLan`).
  - Cho phép bật nhắc thuốc mới từ đơn thuốc của một lần khám: chọn bệnh án → chọn thuốc trong đơn → tự gợi ý khung giờ mặc định theo buổi `sáng (07:00)`, `trưa (12:00)`, `chiều (17:00)`, `tối (21:00)` và liều mỗi lần; cho phép thêm/xóa giờ uống và tắt nhắc thuốc (`xoaNhacThuoc`).
- **`ThongBaoPage.tsx` (FR-BN-16, BR-22):**
  - Hiển thị thông báo in-app phân trang 10 mục/trang (`nguoiDungApi.thongBao`). Bấm vào thông báo mới sẽ đánh dấu đã xem (`daXemThongBao`), nút thùng rác cho phép xóa thông báo (`xoaThongBao`).
