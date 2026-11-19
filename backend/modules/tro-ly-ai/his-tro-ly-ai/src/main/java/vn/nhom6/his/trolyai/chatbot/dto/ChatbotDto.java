package vn.nhom6.his.trolyai.chatbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/** DTO chatbot AI 1 (FR-BN-17, BR-23). */
public final class ChatbotDto {

    private ChatbotDto() {
    }

    public record TinNhan(long id, int soThuTu, boolean laTroLy, String noiDung, LocalDateTime ngayTao) {
    }

    public record HoiThoai(long id, String trangThai, List<TinNhan> tinNhan) {
    }

    public record GuiTinNhan(
            @NotBlank(message = "Vui lòng nhập nội dung.") @Size(max = 1000, message = "Tin nhắn tối đa 1000 ký tự.") String noiDung) {
    }

    /** Khoa backend gợi ý — frontend hiện nút "Xem bác sĩ khoa …" dẫn tới trang tìm bác sĩ lọc sẵn khoa. */
    public record GoiYKhoa(int khoaId, String tenKhoa) {
    }

    /** {@code nguon}: MO_HINH_NOI_BO | GEMINI | QUY_TAC. {@code capCuu}: frontend hiện nút gọi 115. */
    public record TraLoi(TinNhan cauHoi, TinNhan traLoi, GoiYKhoa goiY, boolean capCuu, String nguon) {
    }
}
