package vn.nhom6.his.trolyai.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** DTO trợ lý sức khỏe AI 1 (FR-BN-17, BR-23). */
public final class TroLyDto {

    private TroLyDto() {
    }

    /** {@code the}: thẻ hiện dưới câu trả lời (rỗng với tin của bệnh nhân). */
    public record TinNhan(long id, int soThuTu, boolean laTroLy, String noiDung, LocalDateTime ngayTao, List<The> the) {
    }

    /** {@code hoSoId}: hồ sơ đang chọn trong phiên (memory), null khi chưa chọn. */
    public record HoiThoai(long id, String trangThai, Long hoSoId, List<TinNhan> tinNhan) {
    }

    public record GuiTinNhan(
            @NotBlank(message = "Vui lòng nhập nội dung.") @Size(max = 1000, message = "Tin nhắn tối đa 1000 ký tự.") String noiDung,
            Long hoSoId, GoiYChat goiY) {
    }

    public record ChonHoSo(@NotNull(message = "Vui lòng chọn hồ sơ.") Long hoSoId) {
    }

    /**
     * Thẻ do backend dựng từ KẾT QUẢ CÔNG CỤ (không từ chữ mô hình viết): {@code LICH_KHAM}, {@code THONG_TIN},
     * {@code THEO_DOI}, {@code CHON_HO_SO}, {@code GOI_Y_KHOA}, {@code NGUON}. Chỉ chứa id và dữ liệu công khai — dữ liệu
     * cá nhân (đơn thuốc, phiếu) do giao diện tự gọi API có sẵn bằng JWT của bệnh nhân.
     */
    public record The(String loai, Map<String, Object> duLieu) {
    }

    /**
     * {@code nguon}: MO_HINH_NOI_BO | QUY_TAC | CHE_DO_LUAT. {@code capCuu}: frontend hiện nút gọi 115. Thẻ nằm trong
     * {@code traLoi.the()}.
     */
    public record TraLoi(TinNhan cauHoi, TinNhan traLoi, boolean capCuu, String nguon) {
    }
}
