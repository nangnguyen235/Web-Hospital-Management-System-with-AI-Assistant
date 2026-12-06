# Tài liệu Frontend: Custom Hook và Component dùng chung

Tài liệu mô tả hook phân trang và 12 component trong `frontend/src/components/General/`, tương ứng với các task `080`–`085`.

## 1. Hook `useDanhSachPhanTrang` (`frontend/src/hooks/useDanhSachPhanTrang.ts` — task 080)

- **Kiểu dữ liệu xuất ra:**
  - `Cot<T>`: mô tả cột bảng (`nhan`, `hien`, `anDuoi?: 'sm' | 'md' | 'lg'`, `rong?: number`).
  - `ThaoTac<T>`: mô tả hành động dòng (`nhan`, `onChon`, `mau?`, `an?`).
  - `thaoTacXoa<T extends { daXoa: boolean }>(onChon)`: helper trả về `ThaoTac<T>` cho các danh mục xóa mềm (hiển thị `"Khôi phục"` màu `success.main` khi `daXoa === true`, ngược lại `"Xóa"` màu `error.main`).
- **Hành vi hook `useDanhSachPhanTrang<T>(tai)`:**
  - Quản lý state `duLieu` (`PagedResult<T> | null`), `timTheo`, `trang` (chỉ số từ `0` để khớp `TablePagination`), `soDong` (mặc định `10`) và bộ đếm `taiLai`.
  - Khi gọi API `tai(timTheo, trang + 1, soDong)`, chuyển đổi chỉ số trang sang 1-based (`trang + 1`) và dùng cờ hủy `huy` để tránh cập nhật state sau unmount.
  - Bắt lỗi và thông báo qua `notistack` (`layThongBaoLoi(e)`).
  - Cung cấp `lamMoi()` (tăng `taiLai`) và `tim(tuKhoa)` (reset `trang` về `0` và gán `tuKhoa.trim()`).

## 2. Các component bảng dữ liệu và hiển thị (tasks 081–083)

- **`BangDonThuoc.tsx` (task 081):**
  - Hiển thị đơn thuốc tham khảo (`DonThuoc | null`, BR-18: chỉ kê để tham khảo, không bán).
  - Nếu `don` rỗng hoặc chưa có thuốc, hiển thị `"Chưa kê thuốc."`.
  - Hiển thị tên thuốc, số lượng + đơn vị (`TEN_DON_VI`), cách dùng (`soLuongMoiLan × soLanMoiNgay lần/ngày`, ghép các buổi `sáng`, `trưa`, `chiều`, `tối`, số ngày và `huongDan`), thành tiền (`dinhDangTien`), cột `thaoTac` tùy chọn, cùng dòng tổng `maDonThuoc` và tổng tiền tham khảo.
- **`BangHoSo.tsx` (task 081):**
  - Bảng gọn hiển thị danh sách `HoSo[]`: họ tên (gắn `Chip "Đã xóa"` nếu `daXoa`), ngày sinh (`hienNgay`), giới tính (`TEN_GIOI_TINH`), CCCD, mã bệnh nhân và cột `thaoTac` tùy chọn. Dùng trong trang chi tiết của Admin và tra cứu của điều dưỡng.
- **`BangLich.tsx` (task 081):**
  - Bảng lịch khám bác sĩ (`Lich[] | null`). Hiển thị `<Loading />` khi `lich === null`.
  - Các cột: ngày (`tenThu` + `hienNgay`), buổi (`Chip` `info` cho `SANG`, `warning` cho `CHIEU`), bác sĩ (ẩn nếu `anBacSi` là `true`), phòng, dịch vụ (ẩn dưới `md`), tỷ lệ đặt `soDaDat/soLuot` và cột `thaoTac` tùy chọn.
- **`BangQuanLy.tsx` (task 082):**
  - Bảng quản trị tổng quát gắn trực tiếp với `DanhSachPhanTrang<T>`.
  - Có thanh tìm kiếm submit form gọi `ds.tim(tuKhoa)` (nếu truyền `goiYTim`), vùng `boLoc` tùy biến, cột `STT` tự tính `trang * soDong + i + 1`, cột ẩn responsive theo `anDuoi`, menu 3 chấm (`MoreVertRoundedIcon`) lọc thao tác theo `t.an?.(dong)`, và `TablePagination` hỗ trợ `10, 20, 50` dòng/trang.
- **`BangXetNghiem.tsx` (task 082):**
  - Bảng xét nghiệm (`XetNghiem[]`) gồm mã xét nghiệm, dịch vụ, phòng + số thứ tự, giá, trạng thái (`TEN_TRANG_THAI_XN`, kèm chip `"Chưa thanh toán"` màu `warning` nếu `!x.daThanhToan`), kết quả text và nút **Xem file** nếu `x.coFileKetQua`.
  - Khi bấm **Xem file**, gọi `hoSoBenhAnApi.urlKetQua(id)` để lấy Presigned URL có hạn 15 phút (NFR-04) và mở tab mới bằng `window.open(url, '_blank', 'noopener')`.
- **`ChipDaXoa.tsx` (task 083):**
  - Render `<Chip size="small" />` hiển thị `"Hoạt động"` (`color="success"`, `variant="filled"`) hoặc `"Đã xóa"` (`color="default"`, `variant="outlined"`).

## 3. Các component chọn lựa và hộp thoại (tasks 083–085)

- **`ChonHoSo.tsx` (task 083):**
  - Tải danh sách hồ sơ của tài khoản bệnh nhân (`nguoiDungApi.hoSo()`), tự khôi phục hồ sơ đã chọn từ `sessionStorage` theo khóa `thehos_ho_so_dang_chon` (hoặc lấy hồ sơ đầu tiên) và lưu lại mỗi khi người dùng đổi chọn.
- **`ChonPhong.tsx` (task 083):**
  - Tải danh sách phòng theo `loai` (`PHONG_KHAM` hoặc `PHONG_XET_NGHIEM`). Với phòng khám, gọi thêm `lichKhamApi.phongHomNay()` để nhóm các phòng **Được phân công hôm nay** lên đầu danh sách và các **Phòng khác** phía dưới (vẫn cho phép chọn phòng khác theo BR-08, BR-13).
  - Nhớ phòng vừa chọn theo từng loại phòng vào `localStorage` với khóa `thehos_phong_lam_viec_${loai}`.
- **`DanhSachBacSi.tsx` (task 084):**
  - Bộ lọc tìm bác sĩ công khai (FR-BN-07): tìm theo từ khóa tên bác sĩ, chuyên khoa (`khoaCongKhai`), học hàm (`TEN_HOC_HAM`).
  - Phân trang 9 bác sĩ/trang (`MOI_TRANG = 9`) qua `nguoiDungApi.timBacSi`, hiển thị lưới thẻ gồm ảnh đại diện, học hàm + họ tên, chuyên khoa, điểm đánh giá sao và nút hành động (`nutChon`, mặc định `"Đặt khám"`).
- **`DialogHoSo.tsx` (task 084):**
  - Hộp thoại thêm/sửa hồ sơ bệnh nhân bọc ngoài `DialogForm`, dùng `key` thay đổi theo trạng thái mở/ID hồ sơ để reset form sạch sẽ mỗi lần mở.
  - Kiểm tra 3 trường bắt buộc theo BR-03: `hoTen`, `ngaySinh`, `gioiTinh`. Các trường tùy chọn gồm số điện thoại, email (dùng để tìm lại hồ sơ), số CCCD, dân tộc (`danhMucApi.danToc()`), địa chỉ.
- **`DialogOtp.tsx` (task 085):**
  - Hộp thoại nhập mã OTP 6 chữ số gửi qua email (BR-02: hiệu lực 5 phút). Tự lọc chỉ giữ ký tự số và giới hạn tối đa 6 ký tự (`hopLe = /^\d{6}$/.test(otp)`), hỗ trợ nút **Gửi lại mã** tùy chọn qua prop `onGuiLai`.
- **`QrThanhToan.tsx` (task 085):**
  - Hộp thoại hiển thị mã QR VNPAY bằng `QRCodeSVG` (`size={220}`), số tiền (`dinhDangTien`) và liên kết mở trang thanh toán trực tiếp.
  - Tự động polling trạng thái giao dịch qua `vienPhiApi.giaoDich(giaoDichId)` mỗi **5 giây** (`setInterval(..., 5000)`, NFR-01) cho đến khi `trangThai` chuyển khỏi `DANG_XU_LY` (`THANH_CONG` hoặc `THAT_BAI`), hiển thị `Alert` tương ứng và gọi callback `onXong?.(g.trangThai === 'THANH_CONG')`.
