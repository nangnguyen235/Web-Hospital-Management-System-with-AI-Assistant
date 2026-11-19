package vn.nhom6.his.trolyai.chung.services;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;

/**
 * Hỏi mô hình nội bộ (Ollama, container ai-model); lỗi hoặc quá giờ thì hỏi Gemini một lần nếu cờ dự phòng bật và có khóa
 * (modular-monolith.md mục 4 — LLM). Cả hai lỗi → {@link Optional#empty()}, bên gọi trả câu cố định.
 */
@Service
public class TroLyMoHinhService {

    private static final Logger log = LoggerFactory.getLogger(TroLyMoHinhService.class);

    private final TroLyAiProperties cauHinh;
    private final MoHinhChuanOpenAi noiBo;
    /** null khi chưa cấu hình khóa Gemini. */
    private final MoHinhChuanOpenAi gemini;

    public TroLyMoHinhService(TroLyAiProperties cauHinh) {
        this.cauHinh = cauHinh;
        this.noiBo = taoClient(cauHinh.moHinhNoiBo(), "Mô hình nội bộ");
        this.gemini = cauHinh.gemini() != null && cauHinh.gemini().coKhoa() ? taoClient(cauHinh.gemini(), "Gemini") : null;
    }

    private static MoHinhChuanOpenAi taoClient(TroLyAiProperties.MoHinh m, String nhan) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(m.giayCho() > 0 ? m.giayCho() : 60));
        RestClient.Builder builder = RestClient.builder().requestFactory(factory).baseUrl(m.url());
        if (m.coKhoa()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + m.khoa());
        }
        return new MoHinhChuanOpenAi(builder.build(), m.ten(), nhan);
    }

    public Optional<KetQua> hoi(List<TinNhanMoHinh> tinNhan) {
        try {
            return Optional.of(new KetQua(noiBo.traLoi(tinNhan, cauHinh.soTokenToiDa(), cauHinh.nhietDo()),
                    NguonTraLoi.MO_HINH_NOI_BO));
        } catch (MoHinhChuanOpenAi.LoiMoHinh e) {
            log.warn("{}", e.getMessage());
        }
        if (gemini != null && cauHinh.duPhongGemini()) {
            try {
                return Optional.of(new KetQua(gemini.traLoi(tinNhan, null, cauHinh.nhietDo()), NguonTraLoi.GEMINI));
            } catch (MoHinhChuanOpenAi.LoiMoHinh e) {
                log.warn("{}", e.getMessage());
            }
        }
        return Optional.empty();
    }

    public record KetQua(String noiDung, NguonTraLoi nguon) {
    }
}
