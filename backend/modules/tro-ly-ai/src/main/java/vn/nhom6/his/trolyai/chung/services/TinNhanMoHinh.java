package vn.nhom6.his.trolyai.chung.services;

import java.util.List;

/**
 * Một tin gửi cho mô hình theo chuẩn OpenAI: {@code role} = system | user | assistant | tool. Tin của trợ lý có thể chỉ
 * gồm lời gọi công cụ ({@code goiCongCu}); tin {@code tool} trả kết quả cho lời gọi {@code idGoi}.
 */
public record TinNhanMoHinh(String role, String content, List<GoiCongCu> goiCongCu, String idGoi) {

    public TinNhanMoHinh(String role, String content) {
        this(role, content, List.of(), null);
    }

    public static TinNhanMoHinh troLyGoi(String content, List<GoiCongCu> goi) {
        return new TinNhanMoHinh("assistant", content, List.copyOf(goi), null);
    }

    public static TinNhanMoHinh ketQuaCongCu(String idGoi, String noiDung) {
        return new TinNhanMoHinh("tool", noiDung, List.of(), idGoi);
    }
}
