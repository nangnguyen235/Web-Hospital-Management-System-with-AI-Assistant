package vn.nhom6.his.trolyai.chatbot.services;

import java.util.List;
import vn.nhom6.his.trolyai.chung.services.VanBan;

/**
 * Luật cấp cứu của BR-23 chạy ở backend, TRƯỚC khi gọi mô hình: khớp thì trả câu khuyên gọi 115, không gọi mô hình,
 * không gợi ý lịch. Mô hình cũng được train để khuyên 115 cho câu lọt khỏi danh sách này.
 */
final class NhanDienCapCuu {

    /** So trên câu có dấu (chữ thường, NFC). */
    private static final List<String> CO_DAU = List.of(
            "khó thở", "thở không được", "không thở được", "ngừng thở", "thở rít", "tím tái",
            "đau ngực dữ dội", "đau thắt ngực", "tức ngực dữ dội",
            "ngất", "ngất xỉu", "bất tỉnh", "mất ý thức", "lơ mơ", "li bì", "co giật",
            "bị liệt", "liệt nửa người", "yếu nửa người", "méo miệng", "nói ngọng đột ngột", "đột quỵ",
            "nôn ra máu", "ho ra máu", "đi ngoài ra máu", "chảy máu nhiều", "chảy rất nhiều máu", "chảy máu không cầm",
            "tự tử", "tự sát", "muốn chết", "không muốn sống",
            "ngộ độc", "uống nhầm", "quá liều", "sốc phản vệ", "điện giật", "rắn cắn", "hóc dị vật", "bỏng nặng");

    /** So trên câu đã bỏ dấu — chỉ những cụm không nhầm nghĩa khi mất dấu ("tu tu" có thể là "từ từ", "tim tai" là "tìm tài"). */
    private static final List<String> KHONG_DAU = List.of(
            "kho tho", "tho khong duoc", "khong tho duoc", "ngung tho", "dau nguc du doi", "dau that nguc",
            "ngat xiu", "bat tinh", "mat y thuc", "co giat", "meo mieng", "dot quy",
            "non ra mau", "ho ra mau", "chay mau nhieu", "chay mau khong cam", "khong muon song",
            "ngo doc", "qua lieu", "soc phan ve", "dien giat", "ran can");

    private NhanDienCapCuu() {
    }

    static boolean laCapCuu(String cau) {
        String t = VanBan.thuong(cau);
        if (CO_DAU.stream().anyMatch(c -> VanBan.chuaCum(t, c))) {
            return true;
        }
        String k = VanBan.boDau(t);
        return KHONG_DAU.stream().anyMatch(c -> VanBan.chuaCum(k, c));
    }
}
