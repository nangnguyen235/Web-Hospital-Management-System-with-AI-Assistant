package vn.nhom6.his.trolyai.agent.services;

import java.util.List;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.services.HoiThoaiService.NhatKyCongCu;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;

/**
 * Kết quả một tin của agent.
 *
 * @param doMoHinhViet câu do mô hình viết → phải qua guardrail đầu ra; câu mẫu của backend thì không cần
 * @param laTuVan      có dùng tài liệu sức khỏe → thêm dòng "chỉ để tham khảo"
 */
public record KetQuaAgent(String noiDung, List<TroLyDto.The> the, List<NhatKyCongCu> nhatKy, NguonTraLoi nguon,
                          boolean laTuVan, boolean doMoHinhViet) {
}
