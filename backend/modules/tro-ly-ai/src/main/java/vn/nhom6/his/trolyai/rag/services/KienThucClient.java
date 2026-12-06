package vn.nhom6.his.trolyai.rag.services;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.nhom6.his.trolyai.chung.services.AiModelHttp;
import vn.nhom6.his.trolyai.chung.services.LoiMoHinh;
import vn.nhom6.his.trolyai.rag.constant.PhamVi;

/** Tìm đoạn tài liệu ở ai-model ({@code POST /v1/tim-kiem}: FAISS + multilingual-e5-small) trong các phạm vi được phép. */
@Service
@RequiredArgsConstructor
public class KienThucClient {

    private static final Duration HET_HAN_TOI_DA = Duration.ofSeconds(10);

    private final AiModelHttp http;

    /** @throws LoiMoHinh khi ai-model lỗi — bên gọi chuyển sang chế độ luật */
    public List<DoanKienThuc> tim(String cauHoi, List<PhamVi> phamVi, int k, Duration conLai) {
        Duration hetHan = conLai.compareTo(HET_HAN_TOI_DA) < 0 ? conLai : HET_HAN_TOI_DA;
        Map<String, Object> kq = http.post("/v1/tim-kiem",
                Map.of("cau_hoi", cauHoi, "pham_vi", phamVi.stream().map(Enum::name).toList(), "k", k), hetHan);
        List<DoanKienThuc> ds = new ArrayList<>();
        if (kq.get("ket_qua") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> d && d.get("noi_dung") instanceof String noiDung
                        && d.get("pham_vi") instanceof String pv && phamVi.stream().anyMatch(p -> p.name().equals(pv))) {
                    ds.add(new DoanKienThuc(String.valueOf(d.get("tai_lieu")), String.valueOf(d.get("tieu_de")), noiDung, pv));
                }
            }
        }
        return ds;
    }

    /** Một đoạn tài liệu — kiểm lại phạm vi ở backend lần nữa (phòng ai-model trả sai). */
    public record DoanKienThuc(String taiLieu, String tieuDe, String noiDung, String phamVi) {
    }
}
