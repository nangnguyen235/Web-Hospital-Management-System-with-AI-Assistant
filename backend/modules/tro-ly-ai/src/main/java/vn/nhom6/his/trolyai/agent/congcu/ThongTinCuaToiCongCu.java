package vn.nhom6.his.trolyai.agent.congcu;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;

/**
 * {@code xem_thong_tin_cua_toi}: thẻ {@code THONG_TIN} — giao diện tự gọi API có sẵn bằng JWT của bệnh nhân nên quyền sở
 * hữu được kiểm như trang thường; đơn thuốc hiện NGUYÊN VĂN của bác sĩ. Mô hình chỉ nhận "đã hiển thị", không thấy dữ liệu.
 */
@Component
@RequiredArgsConstructor
class ThongTinCuaToiCongCu implements CongCu {

    enum Muc { PHIEU_KHAM, DON_THUOC, NHAC_THUOC, LICH_SU_KHAM, LICH_SAP_TOI, THANH_TOAN_KHAM }

    private final ChonHoSo chonHoSo;

    @Override
    public String ten() {
        return "xem_thong_tin_cua_toi";
    }

    @Override
    public KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc) {
        Muc muc = thamSo.enumTuyChon("muc", Muc.class).orElseThrow(() -> new ThamSoSai("thiếu muc"));
        ChonHoSo.KetQua hs = chonHoSo.chon(nc, muc.name());
        if (hs.traLoiNgay() != null) {
            return hs.traLoiNgay();
        }
        String cau = switch (muc) {
            case LICH_SAP_TOI -> "Đây là lịch khám sắp tới của hồ sơ đang chọn.";
            case THANH_TOAN_KHAM -> "Đây là các giao dịch đặt khám của hồ sơ. Khi đặt lịch mới, bạn thanh toán qua VNPAY ở bước xác nhận.";
            case PHIEU_KHAM -> "Đây là các phiếu khám gần nhất của hồ sơ đang chọn, kèm số thứ tự và trạng thái.";
            case DON_THUOC -> "Đây là đơn thuốc bác sĩ đã kê, hiện nguyên văn. Bạn dùng thuốc đúng như đơn; "
                    + "có thắc mắc về thuốc thì hỏi bác sĩ đã kê.";
            case NHAC_THUOC -> "Đây là lịch nhắc uống thuốc của bạn. Bạn có thể bật hoặc sửa nhắc ở mục Nhắc uống thuốc.";
            case LICH_SU_KHAM -> "Đây là các lần khám gần nhất của hồ sơ đang chọn.";
        };
        return KetQuaCongCu.ketThuc("Đã hiển thị thẻ " + muc.name() + " của hồ sơ đang chọn.",
                new TroLyDto.The("THONG_TIN", Map.of("muc", muc.name(), "hoSoId", hs.hoSoId())), cau);
    }
}
