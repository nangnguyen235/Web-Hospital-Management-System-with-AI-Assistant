# Tài liệu Frontend: Khu vực Quản trị (Admin)

Tài liệu mô tả các trang quản trị hệ thống trong `frontend/src/pages/admin/`, tương ứng với các task `108`–`113`.

## 1. Thống kê tổng quan (`ThongKePage.tsx` — task 113)

- Đáp ứng **FR-AD-01**, **BR-25**:
  - Cho phép lọc theo khoảng ngày `tu`–`den` (mặc định 30 ngày gần nhất: `congNgay(homNay, -29)` đến `homNay`), gọi `thongKeApi.admin(tu, den)`.
  - Hiển thị 4 thẻ chỉ số tổng hợp: **Doanh thu** (giao dịch thành công, không tính phí cổng), **Lượt đặt khám**, **Bệnh nhân**, **Khoa · Bác sĩ**.
  - Nêu nổi bật khoa có nhiều lượt khám nhất (`tk.khoaNhieuLuotNhat`), bảng phân tích **Theo khoa** (lượt đặt, doanh thu) và biểu đồ thanh ngang `LinearProgress` cho **Lượt đặt theo ngày**.

## 2. Quản lý tài khoản & nhân viên (tasks 111–112)

- **`TaiKhoanPage.tsx` (FR-AD-02 — task 112):**
  - Dùng `useDanhSachPhanTrang` + `BangQuanLy`, lọc theo loại tài khoản (`Tất cả`, `BENH_NHAN`, `NHAN_VIEN`) và tìm theo tên, email, số điện thoại.
  - Hỗ trợ **Xem chi tiết** (`nguoiDungApi.chiTietTaiKhoan`, hiển thị danh sách hồ sơ liên kết bằng `BangHoSo`) và khóa/khôi phục tài khoản qua `thaoTacXoa` (`xoaTaiKhoan` / `khoiPhucTaiKhoan`) kèm `DialogConfirm`.
- **`NhanVienPage.tsx` (FR-AD-03, FR-AD-04, BR-04 — task 111):**
  - Lọc theo `LoaiNhanVien`, tìm kiếm phân trang qua `nguoiDungApi.timNhanVien`.
  - Hỗ trợ thêm/sửa nhân viên (`taoNhanVien`, `suaNhanVien`): khóa chọn `loaiNhanVien` khi sửa; yêu cầu mật khẩu tối thiểu 6 ký tự khi tạo mới; chỉ hiển thị chọn khoa khi khác `QUAN_TRI` và chọn học hàm (`TEN_HOC_HAM`) khi là `BAC_SI`.
  - Thao tác dòng gồm **Đặt/Bỏ cờ trưởng khoa hoặc điều dưỡng trưởng** (`datTruongKhoa` / `boTruongKhoa`), **Bớt khỏi khoa** (`doiKhoa(n.id, null)`), và xóa/khôi phục nhân viên (`xoaNhanVien` / `khoiPhucNhanVien`, đồng bộ trạng thái tài khoản đăng nhập đi kèm).

## 3. Quản lý danh mục: Phòng, Dịch vụ, Thuốc (tasks 109, 112, 113)

- **`PhongPage.tsx` (FR-AD-05, BR-04 — task 112):**
  - Quản lý phòng qua `BangQuanLy` + `danhMucApi.timPhong` (thêm, sửa, xóa mềm/khôi phục).
  - Khi `loaiPhong === 'PHONG_XET_NGHIEM'`, tự tải danh sách dịch vụ `XET_NGHIEM` của khoa đã chọn và bắt buộc gắn `dichVuId` cùng khoa (BR-04); với `PHONG_KHAM` thì gửi `dichVuId: null`.
- **`DichVuPage.tsx` (FR-AD-06 — task 109):**
  - Quản lý dịch vụ khám bệnh và xét nghiệm theo khoa kèm đơn giá (`timDichVu`, `taoDichVu`, `suaDichVu`, `xoaDichVu`, `khoiPhucDichVu`). Kiểm tra tên dịch vụ, khoa và giá không âm (`gia >= 0`).
- **`ThuocPage.tsx` (FR-AD-07, BR-18 — task 113):**
  - Quản lý danh mục thuốc (`timThuoc`, `taoThuoc`, `suaThuoc`, `xoaThuoc`, `khoiPhucThuoc`) với các trường tên thuốc, đơn vị (`TEN_DON_VI`), giá (đồng) và số lượng (theo BR-18: chỉ kê đơn tham khảo, không bán nên số lượng không bị trừ khi kê).

## 4. Quản lý bệnh nhân, Giao dịch và Lịch khám (tasks 108–110)

- **`BenhNhanPage.tsx` (FR-AD-08 — task 108):**
  - Tìm kiếm bệnh nhân theo mã BN, họ tên, CCCD (`nguoiDungApi.timBenhNhan`).
  - Thao tác **Xem chi tiết** gọi song song `nguoiDungApi.chiTietBenhNhan(b.id)` và `thongKeApi.lichSuBenhNhan(b.id)` để xem danh sách hồ sơ liên kết (kèm nút **Xóa / Khôi phục** từng hồ sơ qua `xoaHoSoAdmin` / `khoiPhucHoSoAdmin`) và bảng lịch sử khám.
- **`GiaoDichPage.tsx` (FR-AD-09 — task 109):**
  - Tra cứu giao dịch VNPAY (`vienPhiApi.timKiem`) với bộ lọc khoảng ngày (`tu`, `den`), trạng thái (`TEN_TRANG_THAI_GD`) và loại thanh toán (`TEN_LOAI_TT`), hiển thị mã GD, loại, số tiền, phí cổng, mã ngân hàng, thời gian và chip trạng thái (`MAU_TRANG_THAI_GD`).
- **`LichKhamAdminPage.tsx` (FR-AD-10 — task 110):**
  - Xem toàn bộ lịch khám (`lichKhamApi.lichAdmin`) lọc theo khoa, phòng khám thuộc khoa (chỉ bật khi đã chọn khoa) và khoảng ngày (mặc định 7 ngày từ hôm nay: `homNay` đến `congNgay(homNay, 6)`), hiển thị bằng `BangLich`.
