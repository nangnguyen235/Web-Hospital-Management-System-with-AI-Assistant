package vn.nhom6.his.trolyai.agent.congcu;

import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts.NhanVienInfo;

/** {@code tim_bac_si}: bác sĩ đang làm việc theo khoa và/hoặc tên — thông tin công khai (như trang Tìm bác sĩ). */
@Component
@RequiredArgsConstructor
class TimBacSiCongCu implements CongCu {

    private static final int TOI_DA = 5;

    private final NguoiDungContracts nguoiDung;

    @Override
    public String ten() {
        return "tim_bac_si";
    }

    @Override
    public KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc) {
        Integer khoaId = DocTuCau.khoa(nc.cauHoi(), nc.dsKhoa())   // tên khoa bệnh nhân nói rõ thắng id mô hình đoán
                .or(() -> thamSo.so("khoa_id").map(Long::intValue)).orElse(null);
        String ten = thamSo.chuoi("ten_bac_si", 50).orElse(null);
        if (khoaId != null && nc.khoa(khoaId).isEmpty()) {
            throw new ThamSoSai("khoa_id " + khoaId + " không có trong danh sách khoa");
        }
        if (khoaId == null && ten == null) {
            khoaId = nc.phien().khoaId();
        }
        if (khoaId == null && ten == null) {
            throw new ThamSoSai("cần khoa_id hoặc ten_bac_si — hỏi bệnh nhân muốn khám khoa nào");
        }
        List<NhanVienInfo> ds = nguoiDung.timBacSi(khoaId, ten, TOI_DA);
        if (khoaId != null) {
            nc.capNhatPhien(nc.phien().voiKhoa(khoaId));
        }
        if (ds.size() == 1) {
            nc.capNhatPhien(nc.phien().voiBacSi(ds.getFirst().id()));
        }
        if (ds.isEmpty()) {
            return KetQuaCongCu.choMoHinh("Không tìm thấy bác sĩ phù hợp.");
        }
        return KetQuaCongCu.choMoHinh("Bác sĩ (id: họ tên — khoa):\n" + ds.stream()
                .map(b -> b.id() + ": " + b.hoTen() + " — " + nc.tenKhoa(b.khoaId())).collect(Collectors.joining("\n"))
                + "\nMuốn xem lịch còn chỗ thì gọi tim_lich_kham với bac_si_id.");
    }
}
