package vn.nhom6.his.trolyai.chung.services;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Gọi {@code POST /v1/chat/completions} chuẩn OpenAI của ai-model, có {@code tools} → {@code tool_calls} (BR-23).
 * Kết quả chỉ là đề xuất: backend kiểm tham số và tự chạy công cụ.
 */
@Service
@RequiredArgsConstructor
public class MoHinhChuanOpenAi {

    /** Mô hình có chế độ suy nghĩ (Qwen3…) trả kèm khối {@code <think>} — bỏ đi trước khi hiện cho bệnh nhân. */
    private static final Pattern SUY_NGHI = Pattern.compile("(?s)<think>.*?</think>");
    private static final int DO_DAI_TOI_DA = 2000;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final AiModelHttp http;

    /**
     * @param congCu định nghĩa công cụ (chuẩn OpenAI); rỗng = không cho gọi công cụ
     * @throws LoiMoHinh khi lỗi mạng, quá giờ, HTTP lỗi, hoặc không có cả câu trả lời lẫn lời gọi công cụ
     */
    public PhanHoi goi(List<TinNhanMoHinh> tinNhan, List<Map<String, Object>> congCu, int soTokenToiDa, double nhietDo,
                       Duration hetHan) {
        Map<String, Object> yeuCau = new LinkedHashMap<>();
        yeuCau.put("messages", tinNhan.stream().map(MoHinhChuanOpenAi::sangJson).toList());
        if (congCu != null && !congCu.isEmpty()) {
            yeuCau.put("tools", congCu);
        }
        yeuCau.put("max_tokens", soTokenToiDa);
        yeuCau.put("temperature", nhietDo);
        // ai-model bỏ việc khi backend thôi chờ — request đã quá giờ không chiếm lượt sinh của tin sau (BR-23)
        yeuCau.put("thoi_gian_toi_da_s", Math.max(1, hetHan.toMillis()) / 1000.0);
        return doc(http.post("/v1/chat/completions", yeuCau, hetHan));
    }

    static Map<String, Object> sangJson(TinNhanMoHinh t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("role", t.role());
        m.put("content", t.content());
        if (t.goiCongCu() != null && !t.goiCongCu().isEmpty()) {
            m.put("tool_calls", t.goiCongCu().stream().map(g -> Map.of("id", g.id(), "type", "function",
                    "function", Map.of("name", g.ten(), "arguments", g.thamSoJson()))).toList());
        }
        if (t.idGoi() != null) {
            m.put("tool_call_id", t.idGoi());
        }
        return m;
    }

    /** {@code choices[0].message}: {@code content} (có thể null) + {@code tool_calls}. */
    static PhanHoi doc(Map<String, Object> phanHoi) {
        if (!(phanHoi.get("choices") instanceof List<?> choices) || choices.isEmpty()
                || !(choices.getFirst() instanceof Map<?, ?> choice) || !(choice.get("message") instanceof Map<?, ?> message)) {
            throw new LoiMoHinh("ai-model trả phản hồi sai định dạng", null);
        }
        String noiDung = message.get("content") instanceof String s ? SUY_NGHI.matcher(s).replaceAll("").strip() : "";
        if (noiDung.length() > DO_DAI_TOI_DA) {
            noiDung = noiDung.substring(0, DO_DAI_TOI_DA);
        }
        List<GoiCongCu> goi = new ArrayList<>();
        if (message.get("tool_calls") instanceof List<?> ds) {
            for (Object o : ds) {
                if (o instanceof Map<?, ?> tc && tc.get("function") instanceof Map<?, ?> fn && fn.get("name") instanceof String ten) {
                    Object thamSo = fn.get("arguments");
                    String json = thamSo instanceof String s ? s : JSON.writeValueAsString(thamSo == null ? Map.of() : thamSo);
                    goi.add(new GoiCongCu(tc.get("id") instanceof String id ? id : "goi_" + goi.size(), ten, json));
                }
            }
        }
        if (noiDung.isEmpty() && goi.isEmpty()) {
            throw new LoiMoHinh("ai-model trả câu rỗng", null);
        }
        return new PhanHoi(noiDung, List.copyOf(goi));
    }

    /** {@code noiDung} rỗng khi mô hình chỉ gọi công cụ. */
    public record PhanHoi(String noiDung, List<GoiCongCu> goiCongCu) {
    }
}
