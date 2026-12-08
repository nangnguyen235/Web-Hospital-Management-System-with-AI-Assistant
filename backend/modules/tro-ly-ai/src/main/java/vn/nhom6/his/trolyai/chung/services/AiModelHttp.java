package vn.nhom6.his.trolyai.chung.services;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;

/**
 * POST JSON tới container ai-model (mạng Docker nội bộ {@code ai-net}). Mỗi lần gọi có hạn chờ riêng = thời gian còn lại
 * của tin nhắn (BR-23: tổng ≤ 45 giây). Không ghi nội dung tin nhắn vào log (có thể chứa thông tin sức khỏe).
 */
@Component
public class AiModelHttp {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3)).build();
    private final String goc;

    public AiModelHttp(TroLyAiProperties cauHinh) {
        String url = cauHinh.url() == null ? "" : cauHinh.url().strip();
        this.goc = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /**
     * @param hetHan thời gian chờ tối đa của lần gọi này
     * @throws LoiMoHinh lỗi mạng, quá giờ, HTTP lỗi, phản hồi không phải JSON object
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> post(String duongDan, Object body, Duration hetHan) {
        if (hetHan == null || hetHan.isNegative() || hetHan.isZero()) {
            throw new LoiMoHinh("Hết thời gian chờ ai-model", null);
        }
        try {
            HttpRequest yeuCau = HttpRequest.newBuilder(URI.create(goc + duongDan)).timeout(hetHan)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
            HttpResponse<String> phanHoi = http.send(yeuCau, HttpResponse.BodyHandlers.ofString());
            if (phanHoi.statusCode() / 100 != 2) {
                throw new LoiMoHinh("ai-model trả HTTP " + phanHoi.statusCode(), null);
            }
            return JSON.readValue(phanHoi.body(), Map.class);
        } catch (IOException e) {
            throw new LoiMoHinh("ai-model không phản hồi (" + e.getClass().getSimpleName() + ")", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LoiMoHinh("Bị ngắt khi chờ ai-model", e);
        } catch (JacksonException | IllegalArgumentException e) {
            throw new LoiMoHinh("ai-model trả phản hồi sai định dạng", e);
        }
    }
}
