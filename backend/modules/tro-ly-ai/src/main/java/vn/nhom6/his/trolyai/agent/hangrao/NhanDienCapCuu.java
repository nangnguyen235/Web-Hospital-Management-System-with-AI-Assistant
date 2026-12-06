package vn.nhom6.his.trolyai.agent.hangrao;

import vn.nhom6.his.shared.kernel.util.VanBan;

/**
 * Luật cấp cứu của BR-23 chạy ở backend, TRƯỚC khi gọi mô hình: khớp thì trả câu khuyên gọi 115, không gọi mô hình,
 * không gợi ý lịch. Danh sách cụm từ ở {@code tro-ly-ai/luat.json} ({@link LuatTroLy}). Mô hình cũng được train
 * để khuyên 115 cho câu lọt khỏi danh sách này.
 */
public final class NhanDienCapCuu {

    private NhanDienCapCuu() {
    }

    public static boolean laCapCuu(String cau) {
        String t = VanBan.thuong(cau);
        if (LuatTroLy.LUAT.capCuuCoDau().stream().anyMatch(c -> VanBan.chuaCum(t, c))) {
            return true;
        }
        String k = VanBan.boDau(t);
        return LuatTroLy.LUAT.capCuuKhongDau().stream().anyMatch(c -> VanBan.chuaCum(k, c));
    }
}
