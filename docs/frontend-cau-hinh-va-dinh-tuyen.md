# Tài liệu Frontend: Cấu hình, Layout nhân viên và Định tuyến

Tài liệu mô tả các phần cấu hình gói, layout khu vực nhân viên và bảng định tuyến của ứng dụng frontend TheHos (`thehos-frontend`, thư mục `frontend/`), tương ứng với các task `074`, `086`, `114` (và ghi chú `115`).

## 1. Cấu hình dự án (`frontend/package.json` — task 074)

- **Tên gói:** `thehos-frontend` (`"private": true`, `"type": "module"`, phiên bản `0.1.0`).
- **Scripts:**
  - `dev`: `vite` — chạy máy chủ phát triển.
  - `build`: `tsc -b && vite build` — kiểm tra kiểu TypeScript rồi đóng gói production.
  - `lint`: `eslint .` — kiểm tra quy tắc mã nguồn.
  - `test`: `vitest run` — chạy kiểm thử đơn vị với Vitest.
  - `preview`: `vite preview` — xem trước bản build.
- **Thư viện chính (`dependencies`):**
  - Giao diện: `react` (`^19.3.1`), `react-dom` (`^19.3.1`), `@mui/material` (`^9.5.0`), `@mui/icons-material` (`^9.5.0`), `@emotion/react`, `@emotion/styled`, `@fontsource/roboto`.
  - Định tuyến & gọi API: `react-router-dom` (`^7.18.5`), `axios` (`^1.21.0`).
  - Thông báo & QR: `notistack` (`^3.0.2`), `qrcode.react` (`^4.2.0` — dùng để dựng QR VNPAY tại quầy).
- **Công cụ phát triển (`devDependencies`):** `typescript` (`~6.0.3`), `vite` (`^8.3.5`), `@vitejs/plugin-react`, `vitest` (`^5.1.0`), `jsdom`, `@testing-library/react`, `@testing-library/dom`, `@testing-library/jest-dom`, `eslint` (`^10.14.0`), `typescript-eslint`, `eslint-plugin-react-hooks`, `eslint-plugin-react-refresh`.
- **Ghi chú task 115 (`frontend/package-lock.json`):** Khóa phiên bản cây phụ thuộc khớp với `package.json` trên nhánh chính.

## 2. Layout khu vực nhân viên (`frontend/src/layouts/StaffLayout.tsx` — task 086)

`StaffLayout` cung cấp khung giao diện chung cho **Bác sĩ** (`BAC_SI`) và **Điều dưỡng** (`DIEU_DUONG`):

- **Sidebar cố định rộng 280px (`RONG = 280`):**
  - Trên màn hình `md` trở lên dùng `Drawer variant="permanent"`; trên màn hình nhỏ hơn dùng `Drawer` tạm thời mở qua nút menu (`aria-label="Mở menu"`).
  - Hiển thị `<Logo coChu={32} />`, tiêu đề vai trò từ `TEN_VAI_TRO[thongTin.vaiTro]` (gắn thêm `· Trưởng khoa` cho bác sĩ trưởng khoa hoặc `· Trưởng` cho điều dưỡng trưởng khi `thongTin?.laTruongKhoa` là `true`).
  - Lọc danh sách menu (`MENU_BAC_SI` hoặc `MENU_DIEU_DUONG`) theo điều kiện `!m.chiTruongKhoa || thongTin?.laTruongKhoa` để ẩn mục chỉ dành cho trưởng khoa/điều dưỡng trưởng với nhân viên thường.
  - Đánh dấu mục đang chọn bằng `pathname.startsWith(m.toi)`.
  - Phần chân sidebar hiển thị `Avatar` (chữ cái đầu của `hoTen`), vai trò, `hoTen`, và nút **Đăng xuất** gọi `dangXuat()` rồi điều hướng về `/`.
- **Thanh tiêu đề trên & vùng nội dung:**
  - Hiển thị `BRAND.tenDayDu` kèm ngày hiện tại định dạng `vi-VN` (thứ, ngày/tháng/năm).
  - Phòng làm việc không gắn cố định vào layout mà được chọn ở từng trang nghiệp vụ (tuân thủ BR-08: không chặn thao tác theo phân công).
  - Vùng chính render `<Outlet />`.

## 3. Bảng định tuyến (`frontend/src/routes/index.tsx` — task 114)

`routes` (`RouteObject[]`) tổ chức toàn bộ đường dẫn theo layout và phân quyền vai trò (`ProtectedLayout`):

| Nhóm / Layout | Phân quyền | Đường dẫn | Trang đích |
| --- | --- | --- | --- |
| `MainLayout` | Công khai | `/` | `TrangChuPage` |
| `MainLayout` | Công khai | `/tim-bac-si` | `TimBacSiPage` |
| `MainLayout` | Công khai | `/thanh-toan/ket-qua` | `KetQuaThanhToanPage` |
| `MainLayout` → `ProtectedLayout` | `BENH_NHAN` | `/dat-kham/chon-ho-so` | `ChonHoSoPage` |
| `MainLayout` → `ProtectedLayout` | `BENH_NHAN` | `/dat-kham/chon-bac-si` | `ChonBacSiPage` |
| `MainLayout` → `ProtectedLayout` | `BENH_NHAN` | `/dat-kham/chon-ngay` | `ChonNgayPage` |
| `MainLayout` → `ProtectedLayout` | `BENH_NHAN` | `/dat-kham/xac-nhan` | `XacNhanPage` |
| `MainLayout` → `ProtectedLayout` | `BENH_NHAN` | `/tim-lai-ho-so` | `TimLaiHoSoPage` |
| `UserLayout` (trong `/tai-khoan`) | `BENH_NHAN` | `ho-so`, `phieu-kham`, `lich-su-kham`, `xet-nghiem`, `nhac-thuoc`, `thong-bao` | Các trang quản lý cá nhân của bệnh nhân |
| `LogoLayout` | Công khai | `/dang-nhap`, `/dang-ky`, `/quen-mat-khau` | `DangNhapPage`, `DangKyPage`, `QuenMatKhauPage` |
| Không layout | Công khai | `/man-hinh-so/:lichKhamId` | `ManHinhSoPage` |
| `StaffLayout` (trong `/bac-si`) | `BAC_SI` | `benh-nhan`, `benh-an/:id`, `lich-truc` | `BenhNhanPage`, `KhamBenhPage`, `LichTrucBacSiPage` |
| `StaffLayout` (trong `/bac-si`) | `BAC_SI` + `canTruongKhoa` | `quan-ly-lich` | `QuanLyLichPage` |
| `StaffLayout` (trong `/dieu-duong`) | `DIEU_DUONG` | `tiep-nhan`, `so-thu-tu`, `quay`, `xet-nghiem`, `lich-truc` | `TiepNhanPage`, `SoThuTuPage`, `QuayPage`, `PhongXetNghiemPage`, `LichTrucDieuDuongPage` |
| `StaffLayout` (trong `/dieu-duong`) | `DIEU_DUONG` + `canTruongKhoa` | `phan-cong` | `PhanCongPage` |
| `AdminLayout` (trong `/admin`) | `QUAN_TRI` | `thong-ke`, `tai-khoan`, `nhan-vien`, `khoa`, `phong`, `dich-vu`, `thuoc`, `benh-nhan`, `giao-dich`, `lich-kham` | Các trang quản trị hệ thống |
| Fallback | Công khai | `*` | `NotFoundPage` |
