# Tài liệu Frontend: Khu vực Điều dưỡng

Tài liệu mô tả các trang nghiệp vụ của điều dưỡng và điều dưỡng trưởng trong `frontend/src/pages/dieu-duong/`, tương ứng với các task `102`–`107`.

## 1. Lịch trực điều dưỡng (`LichTrucDieuDuongPage.tsx` — task 102)

- Đáp ứng **FR-DD-02**, **BR-08**:
  - Tải song song `lichKhamApi.phanCongCuaToi()` và `lichKhamApi.phongHomNay()`.
  - Hiển thị bảng ma trận **Lịch phân công hằng tuần** theo 7 thứ (`THU = [1..7]`) × 2 buổi (`SANG`, `CHIEU`).
  - Phía dưới hiển thị **Lịch khám hôm nay của phòng được phân công** bằng `BangLich` (`homNay.flatMap((p) => p.lich)`).

## 2. Phân công điều dưỡng — Điều dưỡng trưởng (`PhanCongPage.tsx` — task 103)

- Đáp ứng **FR-DD-12**, **BR-08**:
  - Tải danh sách phân công toàn khoa (`lichKhamApi.phanCongKhoa()`), danh sách điều dưỡng (`nguoiDungApi.nhanVienKhoaToi('DIEU_DUONG')`) và toàn bộ phòng thuộc khoa của điều dưỡng trưởng (`danhMucApi.phong(t.khoaId)`).
  - Bảng phân công sắp xếp theo thứ trong tuần và buổi, hỗ trợ chọn checkbox từng dòng hoặc chọn tất cả để **Xóa một hoặc nhiều** (`lichKhamApi.xoaPhanCong(chon)`) kèm `DialogConfirm`.
  - Hộp thoại **Phân công** cho phép chọn điều dưỡng, chọn phòng và tích chọn nhiều ô ca trực trong ma trận 7 thứ × 2 buổi (`lichKhamApi.phanCong`).

## 3. Phòng xét nghiệm (`PhongXetNghiemPage.tsx` — task 104)

- Đáp ứng **FR-DD-09**..**11**, **BR-17**:
  - Chọn phòng loại `PHONG_XET_NGHIEM` bằng `ChonPhong`.
  - Hiển thị `soDangGoi / soLonNhat` (`hoSoBenhAnApi.soPhong(phong.id)`) và nút **Gọi tiếp 5 số** (`hoSoBenhAnApi.goiTiepXetNghiem(phong.id)`).
  - Chia tab theo trạng thái xét nghiệm (`TEN_TRANG_THAI_XN`), sắp xếp theo `soThuTu`:
    - Ở `CHO_THUC_HIEN`: nút **Nhận** (`nhanXetNghiem`) chỉ bật khi `x.daThanhToan === true` (ngược lại hiển thị `"Chờ thanh toán"` bị vô hiệu hóa).
    - Ở `DANG_THUC_HIEN`: nút **Nhập kết quả** mở `DialogForm` cho phép nhập text kết quả và/hoặc chọn tệp `.pdf,.jpg,.jpeg,.png` dung lượng tối đa **10 MB** (`TOI_DA_MB = 10`), gửi qua `hoSoBenhAnApi.hoanTatXetNghiem(...)` (lưu tệp lên Cloudflare R2).

## 4. Quầy dịch vụ (`QuayPage.tsx` — task 105)

- Đáp ứng **FR-DD-08**, **BR-14** với 2 tab nghiệp vụ:
  - **Tab 1 — Đăng ký khám tại quầy:**
    1. Tìm hồ sơ theo họ tên / số CCCD (`nguoiDungApi.traHoSo`) chọn bằng `BangHoSo`, hoặc tạo hồ sơ không tài khoản bằng `DialogHoSo` (`nguoiDungApi.taoHoSoQuay`).
    2. Chọn phòng khám (`ChonPhong loai="PHONG_KHAM"`) → chọn lịch hôm nay của phòng (`lichHomNayCuaPhong`).
    3. Bấm **Tạo phiếu, thanh toán** (`lichKhamApi.taoPhieuQuay`): hệ thống lấy khung còn chỗ sớm nhất (hết chỗ dồn khung cuối buổi). Nếu chưa thanh toán (`!kq.daThanhToan && kq.urlThanhToan`), mở `QrThanhToan` cho khách quét QR VNPAY và tự cập nhật trạng thái phiếu sau khi thanh toán thành công.
  - **Tab 2 — Thanh toán xét nghiệm:**
    - Tra cứu xét nghiệm theo mã (`hoSoBenhAnApi.traMa`), xem chi tiết qua `BangXetNghiem` và mở `QrThanhToan` (`hoSoBenhAnApi.thanhToan`) nếu chưa thanh toán.

## 5. Gọi số thứ tự (`SoThuTuPage.tsx` — task 106)

- Đáp ứng **FR-DD-07**, **BR-15**:
  - Chọn phòng khám (`ChonPhong loai="PHONG_KHAM"`) → chọn lịch khám hôm nay của phòng (`lichHomNayCuaPhong`).
  - Tải trạng thái hiện tại qua `lichKhamApi.soDangGoi(lichId)` hiển thị số đang gọi cỡ lớn, danh sách các số vừa gọi (`cacSoVuaGoi`) và `soLonNhat`.
  - Nút **Gọi tiếp 5 số** gọi `lichKhamApi.goiTiep(lichId)` (backend phát sự kiện `LuotKhamDaGoi` gửi thông báo cho bệnh nhân); kèm nút **Mở màn hình số** (`/man-hinh-so/${so.lichKhamId}`) mở ở tab mới.

## 6. Tiếp nhận bệnh nhân (`TiepNhanPage.tsx` — task 107)

- Đáp ứng **FR-DD-03**..**06**, **BR-13**:
  - Điều dưỡng chỉ thao tác trên thông tin hành chính, không xem nội dung chuyên môn bệnh án.
  - Chọn phòng khám (`ChonPhong loai="PHONG_KHAM"`), nhập mã phiếu (tự chuyển chữ in hoa) và kiểm tra qua `hoSoBenhAnApi.kiemTraPhieu(maPhieu, phong.id)`.
  - Nếu hồ sơ chưa liên kết mã bệnh nhân (`!phieu.daLienKet`), yêu cầu nhập CCCD; khi `onBlur` gọi `nguoiDungApi.traCccd` để kiểm tra xem bệnh nhân đã tồn tại trong hệ thống hay sẽ được cấp mã bệnh nhân mới.
  - Bấm **Tiếp nhận** (`hoSoBenhAnApi.tiepNhan(...)`) để tạo bệnh án `CHO_KHAM` và hiển thị mã bệnh nhân cùng số thứ tự.
  - Phần **Tra cứu, sửa hồ sơ** bên dưới cho phép tìm theo họ tên/CCCD (`nguoiDungApi.traHoSo`) và chỉnh sửa thông tin hành chính qua `DialogHoSo` (`nguoiDungApi.suaHoSoDieuDuong`).
