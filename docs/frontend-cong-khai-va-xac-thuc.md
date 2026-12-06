# Tài liệu Frontend: Trang công khai và Xác thực

Tài liệu mô tả các trang công khai và luồng xác thực người dùng, tương ứng với các task `087`–`089`.

## 1. Trang công khai (task 087)

### 1.1 Kết quả thanh toán VNPAY (`frontend/src/pages/cong-khai/KetQuaThanhToanPage.tsx`)

- Đáp ứng **FR-HT-02**: nhận chuỗi query trả về từ VNPAY (`useLocation().search`) và gọi `vienPhiApi.ketQuaVnpay(search)` một lần duy nhất (chặn gọi lặp bằng `useRef(false)` cho React StrictMode).
- Backend chịu trách nhiệm kiểm tra chữ ký và xử lý idempotent dùng chung với IPN.
- Hiển thị icon thành công/thất bại, thông báo kết quả (`kq.thongBao` hoặc lỗi), tổng tiền (`dinhDangTien(kq.tongTien)`).
- Nếu giao dịch thành công, `loaiThanhToan === 'DAT_KHAM'`, có `giaoDichId` và người dùng đang đăng nhập (`thongTin`), tự gọi `lichKhamApi.phieuCuaGiaoDich(d.giaoDichId)` để liệt kê chi tiết các phiếu khám vừa tạo (mã phiếu, số thứ tự hoặc `"đang cấp"`, khoa, bác sĩ, phòng, ngày, buổi, khung giờ).
- Cung cấp nút **Xem phiếu khám** (`/tai-khoan/phieu-kham`, hiện khi vai trò là `BENH_NHAN`) và **Về trang chủ** (`/`).

### 1.2 Tìm bác sĩ công khai (`frontend/src/pages/cong-khai/TimBacSiPage.tsx`)

- Đáp ứng **FR-BN-07**: bọc component `DanhSachBacSi` trên nền `MAU.nenDatKham`.
- Khi người dùng bấm **Đặt khám** ở một thẻ bác sĩ, lưu bác sĩ đó vào session đặt khám (`ghiDon({ bacSi: b })`) rồi chuyển sang `/dat-kham/chon-ho-so` để tiếp tục quy trình đặt khám.

## 2. Khu vực xác thực (tasks 088–089)

### 2.1 Đăng ký tài khoản bệnh nhân (`frontend/src/pages/auth/DangKyPage.tsx` — task 088)

- Đáp ứng **FR-BN-01**, **BR-02** theo luồng 2 bước:
  1. Nhập `hoTen`, `email` (kiểm tra regex email), `soDienThoai` (regex `/^0\d{9}$/`, đúng 10 số bắt đầu bằng 0), `matKhau` (tối thiểu 6 ký tự), `nhapLai` (khớp mật khẩu). Bấm **Gửi mã OTP** sẽ gọi `nguoiDungApi.guiOtpDangKy(email, soDienThoai)`.
  2. Sau khi gửi OTP, khóa các trường thông tin cá nhân và hiện thêm ô nhập `otp` (6 chữ số). Bấm **Xác nhận đăng ký** gọi `nguoiDungApi.dangKy(...)`, nhận `accessToken` + `hoTen`, gọi `dangNhap()` và điều hướng thẳng tới trang chủ theo vai trò (`TRANG_CHU_VAI_TRO[tt.vaiTro]`).
- Hỗ trợ nút **Sửa thông tin / gửi lại mã** để quay lại bước 1.

### 2.2 Đăng nhập (`frontend/src/pages/auth/DangNhapPage.tsx` — task 088)

- Hỗ trợ 2 tab phương thức đăng nhập:
  - **Mật khẩu** (**FR-BN-02**, **FR-BS-01**, **FR-DD-01**): nhập email hoặc số điện thoại (`tenDangNhap`) và mật khẩu (có nút bật/tắt ẩn hiện mật khẩu), gọi `nguoiDungApi.dangNhap(...)`.
  - **Mã OTP qua email** (**FR-BN-03**): nhập email → gọi `nguoiDungApi.guiOtpDangNhap(email)` → hiện ô nhập OTP 6 số → gọi `nguoiDungApi.dangNhapOtp(email, otp)` (có nút **Đổi email / gửi lại mã**).
- Sau khi đăng nhập thành công (`vao()`), lưu phiên qua `useAuth().dangNhap(accessToken, hoTen)` và điều hướng ưu tiên về tham số query `?quay-lai=...` (nếu là đường dẫn nội bộ bắt đầu bằng `/`), hoặc về trang mặc định của vai trò (`TRANG_CHU_VAI_TRO[thongTin.vaiTro]`).

### 2.3 Quên mật khẩu (`frontend/src/pages/auth/QuenMatKhauPage.tsx` — task 089)

- Đáp ứng **FR-BN-04**, **BR-02**:
  1. Nhập email đã đăng ký → gọi `nguoiDungApi.guiOtpQuenMatKhau(email)`.
  2. Khóa ô email, mở các ô nhập mã OTP (6 số), mật khẩu mới (tối thiểu 6 ký tự) và nhập lại mật khẩu mới (phải khớp).
  3. Gọi `nguoiDungApi.datLaiMatKhau(...)`; thành công thì thông báo và chuyển về `/dang-nhap`.
