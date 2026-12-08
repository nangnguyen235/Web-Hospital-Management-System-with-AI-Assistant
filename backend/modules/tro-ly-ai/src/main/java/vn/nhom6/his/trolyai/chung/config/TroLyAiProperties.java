package vn.nhom6.his.trolyai.chung.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code his.tro-ly-ai.*} (docker-compose.md mục 4; BR-23). Không có bí mật: ai-model chạy trong mạng nội bộ, không dùng
 * API AI bên ngoài (bỏ Gemini 2026-11-20).
 *
 * @param url              gốc của container ai-model, vd {@code http://ai-model:8000}
 * @param tongGiayCho      thời gian tối đa cho cả một tin (mọi lượt gọi mô hình + công cụ); quá thì chế độ luật
 * @param soVongToiDa      số lượt gọi công cụ tối đa trong một tin
 * @param soTinDongThoi    số tin đang xử lý tối đa toàn hệ thống (mô hình chạy CPU, mỗi lúc một câu)
 * @param khoaMacDinh      tên khoa gợi ý khi câu có triệu chứng chung mà không khớp từ khóa khoa nào
 * @param soTinNhanNguCanh số tin gần nhất gửi kèm làm ngữ cảnh (khớp dữ liệu train)
 * @param soTokenToiDa     độ dài tối đa một câu trả lời của mô hình
 * @param nhietDo          temperature
 */
@ConfigurationProperties(prefix = "his.tro-ly-ai")
public record TroLyAiProperties(String url, int tongGiayCho, int soVongToiDa, int soTinDongThoi, String khoaMacDinh,
                                int soTinNhanNguCanh, int soTokenToiDa, double nhietDo) {
}
