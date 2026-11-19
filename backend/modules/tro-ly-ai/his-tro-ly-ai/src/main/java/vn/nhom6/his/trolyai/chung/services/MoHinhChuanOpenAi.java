package vn.nhom6.his.trolyai.chung.services;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Client {@code POST {url}/chat/completions} chuẩn OpenAI — dùng chung cho Ollama (mô hình tự train) và Gemini.
 * Không ghi nội dung tin nhắn vào log (có thể chứa thông tin sức khỏe).
 */
public class MoHinhChuanOpenAi {

    private static final ParameterizedTypeReference<Map<String, Object>> KIEU = new ParameterizedTypeReference<>() {
    };
    /** Mô hình có chế độ suy nghĩ (Qwen3…) trả kèm khối {@code <think>} — bỏ đi trước khi hiện cho bệnh nhân. */
    private static final Pattern SUY_NGHI = Pattern.compile("(?s)<think>.*?</think>");
    private static final int DO_DAI_TOI_DA = 2000;

    private final RestClient http;
    private final String tenMoHinh;
    private final String nhan;

    /** @param http RestClient đã có baseUrl, timeout, header khóa (nếu có); {@code nhan} chỉ để ghi log */
    public MoHinhChuanOpenAi(RestClient http, String tenMoHinh, String nhan) {
        this.http = http;
        this.tenMoHinh = tenMoHinh;
        this.nhan = nhan;
    }

    /**
     * @param soTokenToiDa null = không giới hạn (Gemini 2.5 dùng một phần token cho bước suy nghĩ nội bộ)
     * @throws LoiMoHinh khi lỗi mạng, quá giờ, HTTP lỗi hoặc phản hồi rỗng
     */
    public String traLoi(List<TinNhanMoHinh> tinNhan, Integer soTokenToiDa, double nhietDo) {
        Map<String, Object> yeuCau = new LinkedHashMap<>();
        yeuCau.put("model", tenMoHinh);
        yeuCau.put("messages", tinNhan.stream().map(t -> Map.of("role", t.role(), "content", t.content())).toList());
        yeuCau.put("temperature", nhietDo);
        if (soTokenToiDa != null) {
            yeuCau.put("max_tokens", soTokenToiDa);
        }
        yeuCau.put("stream", false);
        Map<String, Object> phanHoi;
        try {
            phanHoi = http.post().uri("/chat/completions").contentType(MediaType.APPLICATION_JSON).body(yeuCau)
                    .retrieve().body(KIEU);
        } catch (RestClientResponseException e) {
            throw new LoiMoHinh(nhan + " trả HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new LoiMoHinh(nhan + " không phản hồi (" + e.getClass().getSimpleName() + ")", e);
        }
        String noiDung = SUY_NGHI.matcher(docNoiDung(phanHoi)).replaceAll("").strip();
        if (noiDung.isEmpty()) {
            throw new LoiMoHinh(nhan + " trả câu rỗng", null);
        }
        return noiDung.length() > DO_DAI_TOI_DA ? noiDung.substring(0, DO_DAI_TOI_DA) : noiDung;
    }

    /** {@code choices[0].message.content}. */
    private String docNoiDung(Map<String, Object> phanHoi) {
        if (phanHoi != null && phanHoi.get("choices") instanceof List<?> choices && !choices.isEmpty()
                && choices.getFirst() instanceof Map<?, ?> choice && choice.get("message") instanceof Map<?, ?> message
                && message.get("content") instanceof String content) {
            return content;
        }
        throw new LoiMoHinh(nhan + " trả phản hồi sai định dạng", null);
    }

    /** Mô hình không trả lời được — bên gọi chuyển sang dự phòng. */
    public static class LoiMoHinh extends RuntimeException {

        public LoiMoHinh(String moTa, Throwable nguyenNhan) {
            super(moTa, nguyenNhan);
        }
    }
}
