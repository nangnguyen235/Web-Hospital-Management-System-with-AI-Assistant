package vn.nhom6.his.trolyai.agent.congcu;

import java.util.List;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;

/**
 * Kết quả một công cụ.
 *
 * @param choMoHinh nội dung gửi lại mô hình (tin {@code tool}) — KHÔNG có tên thuốc, chẩn đoán, họ tên
 * @param the       thẻ cho giao diện (dựng từ dữ liệu thật, không từ chữ mô hình)
 * @param cauMau    câu trả lời do backend viết sẵn; khác null thì agent dừng, không gọi mô hình lần nữa (nhanh, an toàn)
 * @param laTuVan   công cụ tra tài liệu sức khỏe → câu trả lời kèm dòng "chỉ để tham khảo"
 */
public record KetQuaCongCu(String choMoHinh, List<TroLyDto.The> the, String cauMau, boolean laTuVan) {

    public KetQuaCongCu {
        the = the == null ? List.of() : List.copyOf(the);
    }

    public static KetQuaCongCu choMoHinh(String noiDung) {
        return new KetQuaCongCu(noiDung, List.of(), null, false);
    }

    public static KetQuaCongCu ketThuc(String choMoHinh, TroLyDto.The the, String cauMau) {
        return new KetQuaCongCu(choMoHinh, the == null ? List.of() : List.of(the), cauMau, false);
    }

    public boolean coCauMau() {
        return cauMau != null;
    }
}
