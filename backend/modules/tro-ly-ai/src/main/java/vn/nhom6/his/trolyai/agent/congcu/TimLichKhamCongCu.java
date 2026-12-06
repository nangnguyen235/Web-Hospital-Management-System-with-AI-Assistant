package vn.nhom6.his.trolyai.agent.congcu;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts.LichConCho;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;

/**
 * {@code tim_lich_kham}: lịch còn chỗ của khoa/bác sĩ trong ≤ 14 ngày → thẻ {@code LICH_KHAM} có nút "Đặt lịch này" (đi
 * qua luồng đặt khám có sẵn, {@code kenh_dat = CHATBOT}). Id trong thẻ lấy từ CSDL — mô hình không bịa được lịch.
 */
@Component
@RequiredArgsConstructor
class TimLichKhamCongCu implements CongCu {

    static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int SO_NGAY_TOI_DA = 14;
    private static final int TOI_DA = 6;

    private final LichKhamContracts lichKham;
    private final NguoiDungContracts nguoiDung;

    enum Buoi { SANG, CHIEU }

    @Override
    public String ten() {
        return "tim_lich_kham";
    }

    @Override
    public KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc) {
        // Khoa, ngày bệnh nhân nói rõ trong câu thì luật đọc, ghi đè tham số mô hình (mô hình nhỏ hay tính lệch ngày).
        Integer khoaId = DocTuCau.khoa(nc.cauHoi(), nc.dsKhoa())
                .or(() -> thamSo.so("khoa_id").map(Long::intValue)).orElse(null);
        Long bacSiId = thamSo.so("bac_si_id").orElse(null);
        Buoi buoi = thamSo.enumTuyChon("buoi", Buoi.class).orElse(null);
        if (khoaId != null && nc.khoa(khoaId).isEmpty()) {
            throw new ThamSoSai("khoa_id " + khoaId + " không có trong danh sách khoa");
        }
        if (bacSiId != null && nguoiDung.layNhanVien(bacSiId)
                .filter(b -> !b.daXoa() && "BAC_SI".equals(b.vaiTro())).isEmpty()) {
            throw new ThamSoSai("bac_si_id " + bacSiId + " không phải bác sĩ đang làm việc");
        }
        if (khoaId == null && bacSiId == null) {
            khoaId = nc.phien().khoaId();
            bacSiId = khoaId == null ? nc.phien().bacSiId() : null;
        }
        if (khoaId == null && bacSiId == null) {
            throw new ThamSoSai("cần khoa_id hoặc bac_si_id — hỏi bệnh nhân muốn khám khoa nào");
        }
        var noi = DocTuCau.khoangNgay(nc.cauHoi(), nc.homNay());
        LocalDate tu = noi.map(DocTuCau.KhoangNgay::tu).or(() -> thamSo.ngay("tu_ngay"))
                .filter(d -> !d.isBefore(nc.homNay())).orElse(nc.homNay());
        LocalDate den = noi.map(DocTuCau.KhoangNgay::den).or(() -> thamSo.ngay("den_ngay")).orElse(tu.plusDays(7));
        if (den.isBefore(tu)) {
            throw new ThamSoSai("den_ngay trước tu_ngay");
        }
        if (ChronoUnit.DAYS.between(tu, den) > SO_NGAY_TOI_DA) {
            den = tu.plusDays(SO_NGAY_TOI_DA);
        }
        List<LichConCho> ds = lichKham.lichConCho(khoaId, bacSiId, tu, den, buoi == null ? null : buoi.name(), TOI_DA);
        if (khoaId != null) {
            nc.capNhatPhien(nc.phien().voiKhoa(khoaId));
        }
        if (bacSiId != null) {
            nc.capNhatPhien(nc.phien().voiBacSi(bacSiId));
        }
        String doiTuong = bacSiId != null && !ds.isEmpty() ? "bác sĩ " + ds.getFirst().tenBacSi()
                : khoaId != null ? "khoa " + nc.tenKhoa(khoaId) : "bác sĩ";
        String khoang = "từ " + NGAY.format(tu) + " đến " + NGAY.format(den);
        if (ds.isEmpty()) {
            return KetQuaCongCu.ketThuc("Không có lịch còn chỗ.", null, "Hiện chưa có lịch còn chỗ của " + doiTuong + " " + khoang
                    + ". Bạn thử khoảng ngày khác hoặc xem trang Tìm bác sĩ nhé.");
        }
        Map<String, Object> the = new LinkedHashMap<>();
        the.put("khoaId", khoaId);
        the.put("bacSiId", bacSiId);
        the.put("lich", ds.stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("lichKhamId", l.lichKhamId());
            m.put("bacSiId", l.bacSiId());
            m.put("tenBacSi", l.tenBacSi());
            m.put("khoaId", l.khoaId());
            m.put("tenKhoa", nc.tenKhoa(l.khoaId()));
            m.put("ngay", l.ngay().toString());
            m.put("buoi", l.buoi());
            m.put("gia", l.gia());
            m.put("soChoCon", l.soChoCon());
            return m;
        }).toList());
        String tomTat = ds.stream().map(l -> NGAY.format(l.ngay()) + " " + ("SANG".equals(l.buoi()) ? "sáng" : "chiều")
                + " — " + l.tenBacSi()).collect(Collectors.joining("; "));
        return KetQuaCongCu.ketThuc("Đã hiển thị thẻ " + ds.size() + " lịch còn chỗ: " + tomTat,
                new TroLyDto.The("LICH_KHAM", the),
                "Đây là các lịch còn chỗ của " + doiTuong + " " + khoang
                        + ". Bạn bấm \"Đặt lịch này\" để chọn khung giờ, hồ sơ rồi thanh toán VNPAY.");
    }
}
