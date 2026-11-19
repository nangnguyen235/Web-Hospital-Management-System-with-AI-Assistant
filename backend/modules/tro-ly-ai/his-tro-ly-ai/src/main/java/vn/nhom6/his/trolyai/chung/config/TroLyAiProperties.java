package vn.nhom6.his.trolyai.chung.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code his.tro-ly-ai.*} (docker-compose.md mục 4): mô hình nội bộ (Ollama trong container ai-model), Gemini dự phòng.
 * Khóa Gemini chỉ lấy từ biến môi trường HIS_GEMINI_API_KEY — KHÔNG ghi vào application.yml (rule 3).
 *
 * @param moHinhNoiBo       Ollama — {@code url} là gốc chuẩn OpenAI, vd {@code http://ai-model:11434/v1}
 * @param gemini            Gemini qua endpoint chuẩn OpenAI; không có khóa thì không dùng
 * @param duPhongGemini     mô hình nội bộ lỗi/quá giờ thì hỏi Gemini (HIS_AI_CHATBOT_DU_PHONG_GEMINI)
 * @param khoaMacDinh       tên khoa gợi ý khi câu có triệu chứng chung mà không khớp từ khóa khoa nào (BR-23)
 * @param soTinNhanNguCanh  số tin gần nhất gửi kèm làm ngữ cảnh (khớp dữ liệu train)
 */
@ConfigurationProperties(prefix = "his.tro-ly-ai")
public record TroLyAiProperties(MoHinh moHinhNoiBo, MoHinh gemini, boolean duPhongGemini, String khoaMacDinh,
                                int soTinNhanNguCanh, int soTokenToiDa, double nhietDo) {

    /** Một máy chủ chuẩn OpenAI chat completions. {@code giayCho}: thời gian chờ đọc tối đa (giây). */
    public record MoHinh(String url, String ten, String khoa, int giayCho) {

        public boolean coKhoa() {
            return khoa != null && !khoa.isBlank();
        }
    }
}
