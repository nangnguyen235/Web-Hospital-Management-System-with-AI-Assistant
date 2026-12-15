package vn.nhom6.his.contracts.hosobenhan;

import java.time.LocalDate;
import java.util.List;

/** Lệnh/hỏi HoSoBenhAn từ module khác (modular-monolith.md mục 3.2). Cài đặt: HoSoBenhAnContractsService. */
public interface HoSoBenhAnContracts {

    /**
     * Tạo bệnh án CHO_KHAM cho phiếu (phiếu QUAY vừa thanh toán — BR-14). Phiếu đã có bệnh án thì trả bệnh án cũ.
     * Phát {@link BenhAnDaTaoIntegrationEvent}.
     */
    long taoBenhAnChoPhieu(long phieuDatKhamId, long lichKhamId, long benhNhanId, long hoSoId);

    /** Phiếu đã được bác sĩ nhận khám hoặc hoàn tất, loại khỏi hàng đợi. */
    List<Long> phieuDaNhanKham(long lichKhamId);

    /** Lịch sử khám của bệnh nhân (Admin xem chi tiết bệnh nhân — FR-AD-08). */
    List<LichSuKham> lichSuCuaBenhNhan(long benhNhanId);

    /**
     * Theo dõi sức khỏe cho trợ lý AI (BR-23, chỉ đọc, dữ liệu có sẵn): lời nhắc uống thuốc của hồ sơ đã tới giờ trong
     * khoảng [{@code tu}, {@code den}] (đã uống / bỏ qua / chưa xác nhận), lần khám xong gần nhất, ngày tái khám hẹn gần nhất.
     * Không trả tên thuốc, chẩn đoán.
     */
    TheoDoiSucKhoe theoDoiSucKhoe(long taiKhoanId, long hoSoId, java.time.LocalDateTime tu, java.time.LocalDateTime den);

    /** Doanh thu xét nghiệm đã thanh toán theo khoa (dịch vụ → khoa), theo ngày chỉ định (BR-25). */
    java.util.Map<Integer, java.math.BigDecimal> doanhThuXetNghiemTheoKhoa(LocalDate tu, LocalDate den);

    record TheoDoiSucKhoe(int daUong, int boQua, int chuaXacNhan, Long lichKhamGanNhatId, LocalDate ngayKhamGanNhat,
                          LocalDate ngayTaiKham, Long lichKhamHenTaiKhamId) {
    }

    record LichSuKham(long benhAnId, long lichKhamId, String trangThai, String chanDoan, LocalDate ngayTaiKham,
                      java.time.LocalDateTime ngayTao) {
    }
}
