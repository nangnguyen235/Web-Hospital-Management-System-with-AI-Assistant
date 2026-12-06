package vn.nhom6.his.trolyai.agent.congcu;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts.HoSoInfo;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;

/**
 * Hồ sơ dùng cho công cụ cá nhân: hồ sơ đang chọn trong phiên nếu VẪN thuộc tài khoản (kiểm lại mỗi lần), tài khoản chỉ
 * có một hồ sơ thì tự chọn; nhiều hồ sơ thì trả thẻ {@code CHON_HO_SO} (giao diện tự lấy danh sách — thẻ không chứa họ tên).
 */
@Component
@RequiredArgsConstructor
class ChonHoSo {

    static final String CHUA_CO_HO_SO = "Tài khoản của bạn chưa có hồ sơ bệnh nhân. Hãy tạo hồ sơ ở mục Hồ sơ bệnh nhân trước.";
    static final String HOI_CHON = "Tài khoản của bạn có nhiều hồ sơ. Bạn chọn hồ sơ cần xem ở thẻ bên dưới nhé.";

    private final NguoiDungContracts nguoiDung;

    /** Có hồ sơ → id (đã ghi vào phiên); không → kết quả trả lời ngay (hỏi chọn hoặc báo chưa có hồ sơ). */
    KetQua chon(NguCanhCongCu nc, String muc) {
        List<HoSoInfo> ds = nguoiDung.hoSoCuaTaiKhoan(nc.taiKhoanId());
        Long dangChon = nc.phien().hoSoId();
        Optional<HoSoInfo> hs = ds.stream().filter(h -> dangChon != null && h.id() == dangChon).findFirst();
        if (dangChon == null && ds.size() == 1) {
            hs = Optional.of(ds.getFirst());
        }
        if (hs.isPresent()) {
            nc.capNhatPhien(nc.phien().voiHoSo(hs.get().id()));
            return new KetQua(hs.get().id(), null);
        }
        if (ds.isEmpty()) {
            return new KetQua(null, KetQuaCongCu.ketThuc("Tài khoản chưa có hồ sơ.", null, CHUA_CO_HO_SO));
        }
        return new KetQua(null, KetQuaCongCu.ketThuc("Bệnh nhân cần chọn hồ sơ trước.",
                new TroLyDto.The("CHON_HO_SO", Map.of("muc", muc)),
                dangChon == null ? HOI_CHON : "Hồ sơ đã thay đổi. Bạn hãy chọn lại hồ sơ muốn hỏi."));
    }

    record KetQua(Long hoSoId, KetQuaCongCu traLoiNgay) {
    }
}
