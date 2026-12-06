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

**Cập nhật trước khi gửi Pull Request:** `main` đã chuyển tới `2c9904fc100d736ec8bd1d33bda152c338bd49ef`. Tại mốc mới này, cả **33 file đã tồn tại**: **8 file trùng** và **25 file khác** bản ZIP khi bỏ qua CRLF/LF. `qrcode.react` đã được khai báo với phiên bản `^4.2.0`; `datKham.test.ts` đã có **5 test**, bổ sung kiểm tra khung trùng ngày/giờ. Các nhận xét về file hoặc dependency còn thiếu ở dưới được ghi theo mốc khảo sát gốc `6c4b5a3`; mô tả chi tiết các task vẫn tham chiếu bản ZIP. Nhánh tài liệu được đặt trên mốc `main` mới trước khi gửi PR.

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

## 2. Dịch vụ danh mục và người dùng — task 075, 078

`frontend/src/services/danhMuc.ts` gom lời gọi danh mục vào `danhMucApi`. Các nhóm dữ liệu gồm khoa, phòng, dịch vụ, thuốc và dân tộc. Kiểu `PagedResult<T>` có `items`, `totalCount`, `page`, `pageSize`; kiểu định danh trong gói này dùng `number`.

| Nhu cầu | Hàm tiêu biểu | Đường dẫn API trong gói |
| --- | --- | --- |
| Khoa công khai | `khoaCongKhai()` | `GET /api/danh-muc/khoa` |
| Tìm khoa để quản lý | `timKhoa(tuKhoa, page, pageSize)` | `GET /api/danh-muc/khoa/quan-ly` |
| Lọc phòng | `phong(khoaId?, loaiPhong?)` | `GET /api/danh-muc/phong` |
| Lọc dịch vụ | `dichVu(khoaId?, loaiDichVu?)` | `GET /api/danh-muc/dich-vu` |
| Chọn thuốc | `chonThuoc(tuKhoa)` | `GET /api/danh-muc/thuoc` |

Các nhóm quản lý có thao tác tạo, sửa, xóa và khôi phục. Trạng thái xóa mềm nằm ở `daXoa`. Giá trị enum gửi lên server như `PHONG_KHAM`, `XET_NGHIEM`, `VIEN` tách khỏi nhãn tiếng Việt hiển thị. `dinhDangTien()` định dạng số theo `vi-VN`, thêm đơn vị `đ`, và hiển thị `—` với giá trị thiếu.

`frontend/src/services/nguoiDung.ts` cung cấp `nguoiDungApi`: đăng nhập bằng mật khẩu hoặc OTP, đăng ký, đặt lại mật khẩu, lấy thông tin tài khoản, quản lý hồ sơ, tìm bác sĩ, thông báo và các API phục vụ nhân viên/Admin.

`gonHoSo()` chuẩn hóa một số trường rỗng thành `null`: giới tính, dân tộc, CCCD, email, số điện thoại và ngày sinh. Không nên diễn giải hàm này là bước kiểm tra toàn bộ dữ liệu; trang nhập và backend vẫn có trách nhiệm kiểm tra trường bắt buộc. Mẫu `HoSo` là hồ sơ khám thuộc tài khoản, còn `ThongTinTaiKhoan` là thông tin đăng nhập; một tài khoản có thể quản lý nhiều hồ sơ.

Luồng tìm lại hồ sơ dùng `timLaiHoSo()` → `guiOtpTimLai(id)` → `xacNhanTimLai(id, otp)`. Kết quả tìm chỉ trả email đã che qua `emailChe` và cờ `coEmail`; việc tìm thấy hồ sơ chưa đồng nghĩa đã liên kết được hồ sơ.

Điểm kiểm tra khi tích hợp: so sánh tên trường, kiểu ID và enum với backend; kiểm tra bộ lọc rỗng, danh sách rỗng, lỗi xác thực và phản hồi phân trang. Service dùng chung `api` từ `services/api.ts`, vì vậy cấu hình kết nối và xử lý token cần được kiểm tra tại lớp dùng chung này.

## 3. Dịch vụ bệnh án và lịch khám — task 076, 077

`frontend/src/services/hoSoBenhAn.ts` đặt gốc API ở `/api/ho-so-benh-an`. Các hàm được nhóm theo luồng sử dụng:

| Luồng | Hàm tiêu biểu | Dữ liệu liên quan |
| --- | --- | --- |
| Tiếp nhận tại quầy | `kiemTraPhieu`, `tiepNhan` | Mã phiếu, phòng, CCCD, kết quả tiếp nhận |
| Khám bệnh | `benhAnCuaLich`, `nhanKham`, `ghi`, `hoanTat` | `BenhAnGon`, `BenhAn`, `GhiBenhAn` |
| Chỉ định và kết quả xét nghiệm | `chiDinh`, `nhanXetNghiem`, `hoanTatXetNghiem` | `XetNghiem`, kết quả chữ và file |
| Kê đơn | `keThuoc`, `xoaThuoc` | `KeThuoc`, `DonThuoc`, cảnh báo từ server |
| Bệnh nhân xem lại | `lichSu`, `benhAnCuaToi`, `danhGia` | Lịch sử, chi tiết và điểm đánh giá |
| Nhắc thuốc | `taoNhacThuoc`, `lanNhacDenGio`, `xacNhanLan` | Lịch nhắc, từng lần nhắc, hành động |

`hoanTatXetNghiem()` dùng `FormData`, chỉ thêm `ketQua` và `file` khi có giá trị. `urlKetQua()` xin URL từ backend trước khi mở file. `traMa()` và `thanhToan()` mã hóa mã xét nghiệm bằng `encodeURIComponent` khi đưa vào đường dẫn.

Các trạng thái cần phân biệt:

- Bệnh án: `CHO_KHAM`, `DANG_KHAM`, `DA_KHAM`.
- Xét nghiệm: `CHO_THUC_HIEN`, `DANG_THUC_HIEN`, `HOAN_THANH`.
- Hành động với lần nhắc thuốc: `DA_NHAN`, `DA_UONG`, `BO_QUA`.

`frontend/src/services/lichKham.ts` cung cấp tra lịch bác sĩ, tạo/sửa lịch, phân công điều dưỡng, gọi số và đặt khám. `datKham(hoSoId, khungGioIds)` gửi ID hồ sơ và danh sách ID khung giờ đến `POST /api/lich-kham/dat-kham`; kết quả có `giaoDichId`, `urlThanhToan`, `hetHan`, `soTien`, `phi` và danh sách `phieu`.

Phiếu khám có trạng thái riêng: `CHO_THANH_TOAN`, `HET_HAN`, `DA_XAC_NHAN`, `DA_TIEP_NHAN`, `VANG_MAT`. Không dùng trạng thái bệnh án để suy ra trạng thái phiếu hoặc giao dịch. Kiểu `SoDangGoi` chứa số đang gọi, các số vừa gọi, phòng và khoa; không chứa họ tên bệnh nhân.

`ngayISO()` lấy ngày theo múi giờ máy chạy trình duyệt; hàm không ép múi giờ Việt Nam. `congNgay()` cộng ngày từ chuỗi `yyyy-MM-dd`; `hienNgay()` đổi cách hiển thị thành `dd/MM/yyyy`. Khi thử trên máy khác múi giờ, cần đối chiếu ngày lịch và dữ liệu backend.

## 4. Thống kê và viện phí — task 079

Hai file của task là `frontend/src/services/thongKe.ts` và `frontend/src/services/vienPhi.ts`.

`thongKeApi.trangChu()` lấy số bác sĩ, khoa và lượt khám. `thongKeApi.admin(tu?, den?)` lấy tổng quan theo khoảng ngày, gồm doanh thu, lượt đặt, số bệnh nhân, số khoa, số bác sĩ và các nhóm theo khoa/ngày. `lichSuBenhNhan(benhNhanId)` phục vụ xem lịch sử từ phía quản trị.

`vienPhiApi` quản lý dữ liệu thanh toán:

| Hàm | Ý nghĩa |
| --- | --- |
| `ketQuaVnpay(queryString)` | Gửi lại nguyên query string về `/api/vien-phi/vnpay/ket-qua`; thêm dấu `?` nếu thiếu |
| `giaoDich(id)` | Đọc trạng thái và số tiền của một giao dịch |
| `cuaToi(page, pageSize)` | Danh sách giao dịch phân trang của tài khoản |
| `timKiem(q)` | Tra giao dịch phía Admin theo khoảng ngày, trạng thái và loại thanh toán |

`TrangThaiGiaoDich` có ba giá trị: `DANG_XU_LY`, `THANH_CONG`, `THAT_BAI`. `LoaiThanhToan` phân biệt `DAT_KHAM` và `XET_NGHIEM`. Đối tượng `GiaoDich` lưu riêng `soTien`, `phi`, `tongTien`.

Giao diện nhận URL thanh toán hoặc hiển thị QR chưa chứng minh giao dịch thành công. Cần lấy kết quả backend qua service và kiểm tra đúng `giaoDichId`. Khi kiểm thử luồng trả về, giữ nguyên query string; không tự sửa các tham số của kết quả VNPAY.

## 5. Hook phân trang — task 080

`frontend/src/hooks/useDanhSachPhanTrang.ts` nhận hàm tải dữ liệu có chữ ký:

```ts
(tuKhoa: string, page: number, pageSize: number) => Promise<PagedResult<T>>
```

Hook trả về `duLieu`, `trang`, `soDong`, `setTrang`, `setSoDong`, `lamMoi`, `tim`. Trang giao diện bắt đầu từ **0**, còn tham số gửi vào API là `trang + 1`; mặc định mỗi trang có **10** dòng.

`tim()` cắt khoảng trắng và đưa về trang đầu. `lamMoi()` tăng bộ đếm để kích hoạt tải lại. Hàm `tai` không nằm trong dependency của effect; trang gọi cần chủ động `lamMoi()` khi bộ lọc bên ngoài thay đổi. Hook báo lỗi bằng `layThongBaoLoi()` và snackbar.

Biến `huy` được bật trong cleanup để bỏ qua kết quả cũ khi effect kết thúc. Nó không hủy request HTTP đã gửi. Hook cũng không tự xóa dữ liệu đang hiển thị trước mỗi lần tải lại.

`Cot<T>` mô tả nhãn cột, cách hiển thị, độ rộng và mốc ẩn cột. `ThaoTac<T>` mô tả nhãn, callback, màu và điều kiện ẩn. `thaoTacXoa()` đổi nhãn giữa “Xóa” và “Khôi phục” theo `daXoa`; thao tác thực tế do callback của trang thực hiện.

Tình huống cần kiểm tra: tìm kiếm từ trang cuối; đổi số dòng; đổi bộ lọc ngoài; phản hồi mạng đến sai thứ tự; trang không có dữ liệu; tải lỗi khi đã có dữ liệu cũ.

## 6. Các bảng dùng chung — task 081, 082

Năm component nằm trong `frontend/src/components/General/`:

| Component | Đầu vào chính | Hành vi trong gói |
| --- | --- | --- |
| `BangDonThuoc.tsx` | `don`, `thaoTac?` | Hiển thị thuốc, số lượng, cách dùng và tổng tham khảo; báo chưa kê thuốc khi danh sách trống |
| `BangHoSo.tsx` | `hoSo`, `thaoTac?` | Hiển thị thông tin hồ sơ, nhãn đã xóa và thao tác do trang truyền vào |
| `BangLich.tsx` | `lich`, `thaoTac?`, `anBacSi?` | Có trạng thái đang tải, danh sách trống, lịch theo buổi và số lượt đã đặt |
| `BangQuanLy.tsx` | `ds`, `cot`, `thaoTac?`, `khoa` | Tìm bằng Enter, phân trang, bộ lọc và menu thao tác từng dòng |
| `BangXetNghiem.tsx` | `ds`, `thaoTac?` | Hiển thị trạng thái xét nghiệm/thanh toán, kết quả chữ và nút xem file |

`BangQuanLy` nối với hook phân trang ở phần 5. STT được tính bằng `trang * soDong + i + 1`. Đổi số dòng trong bảng đưa về trang 0; các lựa chọn là 10, 20, 50. Thuộc tính `anDuoi` của cột điều khiển việc ẩn trên màn hình nhỏ. Menu lọc các thao tác theo hàm `an` trước khi hiển thị.

`BangDonThuoc` trình bày giá tham khảo, không có thao tác bán thuốc. Cách dùng kết hợp số lượng mỗi lần, số lần/ngày, số ngày và các buổi đã chọn từ dữ liệu đơn thuốc.

`BangXetNghiem` gọi `hoSoBenhAnApi.urlKetQua(id)` khi người dùng chọn xem file, rồi mở URL bằng `window.open(..., '_blank', 'noopener')`. Lỗi được hiển thị qua snackbar. Thời hạn và quyền truy cập URL do backend cung cấp; component không tự cấp quyền xem kết quả.

Khi tích hợp cần thử bảng rỗng, giá trị `null`, cột thao tác có/không có, dữ liệu đã xóa và giao diện hẹp. Với file xét nghiệm, kiểm tra cả trường hợp backend từ chối hoặc URL không còn dùng được.

## 7. Bộ chọn và biểu mẫu — task 083, 084

Các file nằm trong `frontend/src/components/General/`.

`ChipDaXoa.tsx` ánh xạ `daXoa` sang nhãn “Đã xóa” hoặc “Hoạt động”, đồng thời đổi màu/kiểu chip. Component chỉ hiển thị trạng thái.

`ChonHoSo.tsx` tải hồ sơ của tài khoản bằng `nguoiDungApi.hoSo()`. Nếu ID đã nhớ còn trong danh sách thì chọn lại; nếu không thì chọn hồ sơ đầu tiên, hoặc trả `null` khi trống. Người dùng đổi hồ sơ sẽ lưu ID vào `sessionStorage` với khóa `thehos_ho_so_dang_chon` và gọi `onChon`.

`ChonPhong.tsx` tải phòng theo `loai`. Với `PHONG_KHAM`, component tải thêm các phòng được phân công hôm nay và xếp thành nhóm riêng. ID phòng được nhớ bằng `localStorage` với khóa `thehos_phong_lam_viec_<loai>`. Nó ưu tiên ID đã nhớ hợp lệ, sau đó phòng được phân công; vẫn cho chọn phòng khác trong danh sách trả về. Vì vậy bộ chọn này không phải cơ chế kiểm soát quyền truy cập nghiệp vụ.

`DanhSachBacSi.tsx` dùng lại ở tìm bác sĩ công khai và bước chọn bác sĩ. Bộ lọc gồm từ khóa tên, khoa và học hàm; mỗi trang **9** bác sĩ. Đổi bộ lọc đưa về trang 1. `onChon` trả đối tượng bác sĩ cho trang cha, còn `nutChon` cho phép đổi nhãn nút.

`DialogHoSo.tsx` hỗ trợ thêm/sửa hồ sơ. Họ tên, ngày sinh và giới tính là ba trường được kiểm tra bắt buộc trước khi gọi `onLuu`. Danh mục dân tộc tải qua service; các trường tùy chọn được khởi tạo từ hồ sơ hiện có. Component con có `key` thay đổi theo trạng thái mở và ID để khởi tạo lại form khi mở hồ sơ khác.

Điểm kiểm tra: ID đã lưu không còn tồn tại, tài khoản không có hồ sơ, storage bị chặn, API trả lỗi, đổi hồ sơ đang sửa và gửi biểu mẫu thiếu trường bắt buộc.

## 8. OTP và QR thanh toán — task 085

`frontend/src/components/General/DialogOtp.tsx` nhận `mo`, `email?`, `dangGui?`, `onDong`, `onXacNhan`, `onGuiLai?`. Ô nhập loại bỏ ký tự không phải số và giới hạn 6 ký tự; nút xác nhận chỉ bật khi chuỗi khớp 6 chữ số và không đang gửi.

Component hiển thị thời hạn OTP 5 phút theo nội dung gói bàn giao. Chú thích mã nhắc giới hạn nhập sai 5 lần, nhưng frontend này không đếm số lần sai hay tự xác minh OTP. Việc xác minh, hết hạn và giới hạn lần thử phải được đối chiếu ở backend. Nút gửi lại chỉ xuất hiện khi có callback `onGuiLai`.

`frontend/src/components/General/QrThanhToan.tsx` nhận URL và ID giao dịch, dùng `QRCodeSVG` từ **`qrcode.react`** để dựng mã. Khi dialog mở và có ID, component đọc trạng thái bằng `vienPhiApi.giaoDich()` mỗi **5 giây**.

- Trạng thái ban đầu là `DANG_XU_LY`.
- Khi backend trả trạng thái cuối, component cập nhật giao diện và gọi `onXong(thanhCong)` một lần trong vòng đời effect.
- Cleanup xóa interval khi đóng dialog hoặc đổi ID. Cờ `xong` bỏ qua cập nhật sau kết thúc, nhưng interval vẫn có thể gửi request cho đến cleanup.
- Lỗi đọc trạng thái hiện bị bỏ qua; không nên hiểu việc chưa có thông báo lỗi là thanh toán đã thành công.

Tại mốc `main` được khảo sát, `frontend/package.json` chưa khai báo `qrcode.react`. Đây là điểm cần phối hợp khi tích hợp task 085 cùng cấu hình frontend; tài liệu này không thêm dependency hoặc sửa mã nguồn.

Tình huống kiểm tra: OTP thiếu/sai định dạng, gửi lại mã, lỗi backend, giao dịch thành công/thất bại, đóng dialog khi đang đợi, đổi giao dịch và mất kết nối trong lúc theo dõi.

## 9. Các trang bệnh nhân — task 090–096

Luồng đặt khám trong gói đi qua bốn bước:

1. `ChonHoSoPage.tsx`: chọn hồ sơ thuộc tài khoản. Nếu đổi sang hồ sơ khác, xóa các khung giờ đã chọn cho hồ sơ cũ.
2. `ChonBacSiPage.tsx`: dùng `DanhSachBacSi` và ghi bác sĩ đã chọn vào đơn tạm.
3. `ChonNgayPage.tsx`: tải lịch từ hôm nay đến hôm nay cộng 30 ngày; yêu cầu đã có hồ sơ và bác sĩ trước khi tiếp tục.
4. `XacNhanPage.tsx`: xem các khung đã chọn, bỏ khung, thêm khoa khác, đồng ý điều kiện rồi gọi `lichKhamApi.datKham()`.

`BuocDatKham.tsx` hiển thị tiến trình của các bước. Trạng thái tạm do `datKham.ts` quản lý. Sau khi tạo phiếu thành công, trang xác nhận xóa đơn tạm rồi chuyển đến `urlThanhToan` do backend trả về. Nếu API tạo phiếu thất bại, trang báo lỗi và cho gửi lại.

Gói mã hiển thị phí tiện ích **15.000 đồng/lượt đặt**, tối đa **3 khung thuộc 3 khoa khác nhau**, giữ chỗ 15 phút và nội dung điều kiện không hủy/hoàn tiền sau thanh toán. Đây là quy tắc ghi trong mã bàn giao; khi triển khai cần đối chiếu cấu hình và xử lý thực tế ở backend. Giá hiển thị ở bước xác nhận không thay thế kết quả tính tiền từ server.

| Trang trong `frontend/src/pages/benh-nhan/` | Hành vi cần đọc và kiểm tra |
| --- | --- |
| `HoSoPage.tsx` | Tải, thêm, sửa và xóa hồ sơ; dùng biểu mẫu hồ sơ chung |
| `LichSuKhamPage.tsx` | Chọn hồ sơ, tải lịch sử, mở bệnh án, đơn thuốc, xét nghiệm và gửi đánh giá |
| `NhacThuocPage.tsx` | Xem lần nhắc đến giờ/theo ngày; tạo nhắc từ thuốc đã kê; xác nhận đã nhận, đã uống hoặc bỏ qua |
| `PhieuKhamPage.tsx` | Tải phiếu theo hồ sơ, theo dõi trạng thái và số gọi; tải lại mỗi 5 giây, dọn interval khi rời effect |
| `ThongBaoPage.tsx` | Phân trang thông báo, đánh dấu đã xem và xóa thông báo |
| `TimLaiHoSoPage.tsx` | Tìm theo mã bệnh nhân hoặc thông tin cá nhân; gửi OTP và xác nhận để liên kết lại hồ sơ |
| `XetNghiemPage.tsx` | Tra mã xét nghiệm, xem kết quả và lấy URL thanh toán nếu cần |

Tìm lại hồ sơ không có email sẽ không bật nút gửi OTP trên trang này. Trang lịch sử dùng API bệnh án của tài khoản; việc giới hạn đánh giá và quyền xem dữ liệu cần được backend thực thi. Các trang cần xử lý trường hợp chưa có hồ sơ, chưa có lịch, chưa có bệnh án và kết nối lỗi.

## 10. Trạng thái đặt khám, kiểm thử và bàn giao — task 097

`frontend/src/pages/benh-nhan/datKham.ts` lưu `DonDatKham` gồm `hoSoId`, `hoTen`, `bacSi`, `chon` vào `sessionStorage`, khóa `thehos_dat_kham`.

| Hàm | Hành vi |
| --- | --- |
| `docDon()` | Đọc JSON rồi ghép với trạng thái mặc định; lỗi đọc/parse trả đơn rỗng |
| `ghiDon(partial)` | Ghép phần thay đổi vào đơn đang lưu và ghi lại |
| `xoaDon()` | Xóa khóa đơn tạm khỏi storage |
| `themKhung(don, khung)` | Bỏ lựa chọn cũ cùng khoa, thêm khung mới; từ chối nếu đã có 3 khoa khác |

Ép kiểu `JSON.parse(...) as DonDatKham` không kiểm tra cấu trúc dữ liệu lúc chạy. Khi storage bị chặn, hàm ghi bắt lỗi và vẫn trả đối tượng mới, nhưng không bảo đảm khôi phục trạng thái giữa các trang. Đây là các tình huống cần thử khi hoàn thiện luồng.

`datKham.test.ts` trong ZIP có **2 test Vitest**: thay khung cũ khi cùng khoa, và từ chối khoa thứ tư trong khi giữ nguyên 3 khung đã lưu. `afterEach` xóa đơn để các test độc lập. Hai test này chưa bao phủ toàn bộ luồng đặt khám, storage, thanh toán hoặc quyền truy cập.

Sau khi đã tích hợp mã và dependency tương thích, chạy từ gốc repository:

```powershell
cd frontend
npm ci
npm run test -- src/pages/benh-nhan/datKham.test.ts
npm run lint
npm run build
```

Đây là hướng dẫn kiểm tra cho bản tích hợp. Trong thay đổi tài liệu này, chưa chạy các lệnh trên và chưa có kết quả kiểm thử ứng dụng. Tại mốc `main` khảo sát, `datKham.test.ts` chưa tồn tại.

| Ca kiểm tra thủ công đề xuất | Kết quả cần đối chiếu khi tích hợp |
| --- | --- |
| Đổi hồ sơ sau khi đã chọn khung | Các khung thuộc hồ sơ cũ được xóa |
| Chọn lại khung thuộc cùng khoa | Khung mới thay khung cũ, không tăng số khoa |
| Thêm khoa thứ tư | Hiển thị lỗi, giữ tối đa 3 khoa |
| Mở thẳng bước chọn ngày thiếu hồ sơ/bác sĩ | Điều hướng về bước còn thiếu |
| Tạo phiếu lỗi hoặc khung vừa hết chỗ | Hiển thị lỗi backend, không báo thanh toán thành công |
| Giao dịch còn xử lý, thành công, thất bại | Giao diện bám trạng thái backend, đúng ID giao dịch |
| Nhập OTP sai/hết hạn; tra hồ sơ không có email | Xử lý theo phản hồi backend và điều kiện của trang |
| Rời trang phiếu khám hoặc đóng dialog QR | Interval của effect được dọn |

Bàn giao tài liệu gồm bảng 19 task, mô tả 33 file và các điểm cần kiểm tra. Khi thực hiện code, nên đọc theo thứ tự service → hook → component → trang; đối chiếu cả router, lớp API chung, dependency và hợp đồng backend. Lịch sử commit tài liệu chỉ ghi việc bổ sung tài liệu, không xác nhận 19 task triển khai đã hoàn tất.
