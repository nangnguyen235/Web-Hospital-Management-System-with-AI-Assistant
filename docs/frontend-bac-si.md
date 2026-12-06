# Tài liệu Frontend: Khu vực Bác sĩ

Tài liệu mô tả các trang nghiệp vụ dành cho bác sĩ và trưởng khoa trong `frontend/src/pages/bac-si/`, tương ứng với các task `098`–`101`.

## 1. Danh sách bệnh nhân theo lịch (`BenhNhanPage.tsx` — task 098)

- Đáp ứng **FR-BS-02**, **FR-BS-03**, **FR-BS-04**, **BR-16**:
  - Tải lịch khám của bác sĩ trong khoảng **hôm qua đến hôm nay** (`lichKhamApi.lichCuaToi({ tu: congNgay(homNay, -1), den: homNay })`) để hỗ trợ bác sĩ nhận khám cả bệnh án thuộc lịch ngày hôm qua (BR-16), mặc định ưu tiên chọn lịch của ngày hôm nay.
  - Chia tab theo trạng thái bệnh án (`TEN_TRANG_THAI_BENH_AN`: Chờ khám, Đang khám, Đã khám), tải qua `hoSoBenhAnApi.benhAnCuaLich(lichId, trangThai)` và sắp xếp tăng dần theo `soThuTu`.
  - Với bệnh án `CHO_KHAM`, nút **Nhận khám** gọi `hoSoBenhAnApi.nhanKham(b.id)` rồi điều hướng sang `/bac-si/benh-an/${b.id}`; nếu lỗi (ví dụ bệnh nhân đã được nhận hoặc đổi trạng thái), tự làm mới danh sách (`taiLai`). Các trạng thái khác hiển thị nút **Mở bệnh án**.

## 2. Màn hình khám bệnh (`KhamBenhPage.tsx` — task 099)

- Đáp ứng **FR-BS-04**, **FR-BS-05**, **FR-BS-07**..**10**, **BR-16**..**19**, **BR-26**:
  - Tải chi tiết bệnh án (`hoSoBenhAnApi.chiTiet(benhAnId)`) và danh mục dịch vụ xét nghiệm (`danhMucApi.dichVu(undefined, 'XET_NGHIEM')`).
  - Nếu bệnh án đang ở trạng thái `CHO_KHAM`, hiển thị thông báo yêu cầu bấm **Nhận khám** trước khi ghi bệnh án.
  - Khi đang khám hoặc đã khám, mở 4 tab:
    1. **Bệnh án:** nhập triệu chứng/chỉ số sinh tồn, chẩn đoán, ngày tái khám (`min` là ngày hiện tại), lưu qua `hoSoBenhAnApi.ghi(...)`.
    2. **Xét nghiệm:** chọn dịch vụ xét nghiệm, ghi chú → `hoSoBenhAnApi.chiDinh(...)`; hiển thị danh sách qua `BangXetNghiem` và cho phép **Xóa** (`xoaXetNghiem`) khi `!x.daThanhToan`.
    3. **Đơn thuốc:** tìm thuốc bất đồng bộ qua `Autocomplete` (`danhMucApi.chonThuoc`), nhập số lượng, lần/ngày, số ngày, liều mỗi lần (bước `0.25`), các buổi (`sáng`, `trưa`, `chiều`, `tối`) và hướng dẫn; gọi `hoSoBenhAnApi.keThuoc(...)` và hiển thị cảnh báo nếu có thuốc trùng (`kq.canhBao`, BR-26), hỗ trợ xóa từng dòng thuốc (`xoaThuoc`).
    4. **Lịch sử trong khoa:** lazy-load khi chuyển sang tab 3 qua `hoSoBenhAnApi.lichSuTrongKhoa(benhAnId)`.
  - Nút **Hoàn tất khám** (khi `trangThai === 'DANG_KHAM'`) mở `DialogConfirm` xác nhận chuyển sang `DA_KHAM` (`hoSoBenhAnApi.hoanTat(benhAnId)`), đồng thời nhắc rõ bác sĩ vẫn sửa được bệnh án, đơn thuốc và chỉ định xét nghiệm sau khi hoàn tất (BR-19).

## 3. Lịch trực cá nhân (`LichTrucBacSiPage.tsx` — task 100)

- Đáp ứng **FR-BS-02**: xem lịch trực cá nhân (`lichKhamApi.lichCuaToi({ tu, den })`) theo khoảng ngày mặc định 4 tuần tới (`homNay` đến `congNgay(homNay, 27)`), hiển thị bằng `BangLich` với cờ `anBacSi`.

## 4. Quản lý lịch khám khoa — Trưởng khoa (`QuanLyLichPage.tsx` — task 101)

- Đáp ứng **FR-BS-11**..**14**, **BR-05**..**07**:
  - Chỉ hiển thị với bác sĩ có quyền trưởng khoa (`canTruongKhoa`).
  - Tải lịch của khoa (`lichKhamApi.lichKhoa({ tu, den })`), danh sách bác sĩ trong khoa (`nguoiDungApi.nhanVienKhoaToi('BAC_SI')`), dịch vụ `KHAM_BENH` và phòng `PHONG_KHAM` thuộc khoa của trưởng khoa.
  - **Tạo lịch (`lichKhamApi.taoLich`):** chọn bác sĩ, dịch vụ, phòng, số lượt mỗi khung (mặc định `5`; mỗi buổi 4 khung 1 giờ: sáng 07:00–11:00, chiều 13:00–17:00), chọn nhiều ngày cho buổi sáng và buổi chiều bằng component nội bộ `ChonNhieuNgay` (`min` là ngày hôm nay).
  - **Sửa / Xóa lịch:** chỉ hiện nút trên các lịch có ngày lớn hơn hôm nay (`l.ngay > homNay`). Sửa (`suaLich`) cho đổi bác sĩ và số lượt mỗi khung (BR-07: chỉ đổi số lượt khi chưa có phiếu); xóa (`xoaLich`) có xác nhận và chỉ xóa được lịch chưa có phiếu.
