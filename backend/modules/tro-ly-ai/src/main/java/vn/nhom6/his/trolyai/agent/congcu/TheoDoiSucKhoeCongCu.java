package vn.nhom6.his.trolyai.agent.congcu;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.contracts.hosobenhan.HoSoBenhAnContracts;
import vn.nhom6.his.contracts.hosobenhan.HoSoBenhAnContracts.TheoDoiSucKhoe;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts.LichInfo;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;

/**
 * {@code theo_doi_suc_khoe}: theo dõi từ dữ liệu CÓ SẴN (không thêm bảng — người dùng chốt 2026-11-20): tỷ lệ uống thuốc
 * 7 ngày qua, lần khám gần nhất, ngày tái khám bác sĩ hẹn → đề xuất tìm lịch tái khám. Câu trả lời do backend viết sẵn.
 */
@Component
@RequiredArgsConstructor
class TheoDoiSucKhoeCongCu implements CongCu {

    private static final int SO_NGAY = 7;
    private static final int TY_LE_TOT = 80;

    private final ChonHoSo chonHoSo;
    private final HoSoBenhAnContracts hoSoBenhAn;
    private final LichKhamContracts lichKham;
    private final Clock clock;

    @Override
    public String ten() {
        return "theo_doi_suc_khoe";
    }

    @Override
    public KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc) {
        ChonHoSo.KetQua hs = chonHoSo.chon(nc, "THEO_DOI");
        if (hs.traLoiNgay() != null) {
            return hs.traLoiNgay();
        }
        LocalDateTime den = LocalDateTime.now(clock); // chỉ tính lời nhắc đã tới giờ
        TheoDoiSucKhoe td = hoSoBenhAn.theoDoiSucKhoe(nc.taiKhoanId(), hs.hoSoId(), den.minusDays(SO_NGAY), den);
        LichInfo hen = td.lichKhamHenTaiKhamId() == null ? null : lichKham.layLich(td.lichKhamHenTaiKhamId()).orElse(null);

        Map<String, Object> the = new LinkedHashMap<>();
        the.put("hoSoId", hs.hoSoId());
        the.put("daUong", td.daUong());
        the.put("boQua", td.boQua());
        the.put("chuaXacNhan", td.chuaXacNhan());
        the.put("ngayKhamGanNhat", td.ngayKhamGanNhat() == null ? null : td.ngayKhamGanNhat().toString());
        the.put("ngayTaiKham", td.ngayTaiKham() == null ? null : td.ngayTaiKham().toString());
        the.put("quaHanTaiKham", td.ngayTaiKham() != null && td.ngayTaiKham().isBefore(nc.homNay()));
        the.put("bacSiId", hen == null ? null : hen.bacSiId());
        the.put("khoaId", hen == null ? null : hen.khoaId());
        the.put("tenKhoa", hen == null ? null : nc.tenKhoa(hen.khoaId()));
        if (hen != null) {
            nc.capNhatPhien(nc.phien().voiKhoa(hen.khoaId()).voiBacSi(hen.bacSiId()));
        }
        String cau = cauThuoc(td) + " " + cauTaiKham(td, hen, nc);
        return KetQuaCongCu.ketThuc("Đã hiển thị thẻ theo dõi sức khỏe: " + cau, new TroLyDto.The("THEO_DOI", the), cau);
    }

    static String cauThuoc(TheoDoiSucKhoe td) {
        int tong = td.daUong() + td.boQua() + td.chuaXacNhan();
        if (tong == 0) {
            return "7 ngày qua chưa có lời nhắc uống thuốc nào.";
        }
        int tyLe = Math.round(td.daUong() * 100f / tong);
        StringBuilder s = new StringBuilder("7 ngày qua bạn đã uống thuốc " + td.daUong() + "/" + tong + " lần nhắc (" + tyLe + "%)");
        if (td.boQua() > 0) {
            s.append(", bỏ qua ").append(td.boQua()).append(" lần");
        }
        if (td.chuaXacNhan() > 0) {
            s.append(", ").append(td.chuaXacNhan()).append(" lần chưa xác nhận");
        }
        s.append('.');
        if (tyLe < TY_LE_TOT) {
            s.append(" Bạn cố gắng uống thuốc đúng giờ theo đơn; nếu khó dùng thuốc, hãy hỏi lại bác sĩ đã kê.");
        }
        return s.toString();
    }

    static String cauTaiKham(TheoDoiSucKhoe td, LichInfo hen, NguCanhCongCu nc) {
        String khoa = hen == null ? "" : " (khoa " + nc.tenKhoa(hen.khoaId()) + ")";
        if (td.ngayTaiKham() != null && !td.ngayTaiKham().isBefore(nc.homNay())) {
            return "Bác sĩ hẹn tái khám ngày " + TimLichKhamCongCu.NGAY.format(td.ngayTaiKham()) + khoa
                    + ". Bạn bấm \"Tìm lịch tái khám\" để đặt lịch.";
        }
        if (td.ngayTaiKham() != null) {
            return "Lịch tái khám bác sĩ hẹn ngày " + TimLichKhamCongCu.NGAY.format(td.ngayTaiKham()) + khoa
                    + " đã qua — bạn nên đặt lịch khám lại sớm.";
        }
        if (td.ngayKhamGanNhat() != null) {
            return "Lần khám gần nhất ngày " + TimLichKhamCongCu.NGAY.format(td.ngayKhamGanNhat())
                    + "; bác sĩ chưa hẹn ngày tái khám.";
        }
        return "Hồ sơ này chưa có lần khám nào.";
    }
}
