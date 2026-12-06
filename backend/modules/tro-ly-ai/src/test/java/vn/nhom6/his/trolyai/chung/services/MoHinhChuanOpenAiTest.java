package vn.nhom6.his.trolyai.chung.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;

/** Gọi đúng endpoint chuẩn OpenAI của ai-model (có tools), đọc tool_calls; lỗi HTTP/quá giờ → LoiMoHinh. */
class MoHinhChuanOpenAiTest {

    private HttpServer server;
    private final AtomicReference<String> yeuCau = new AtomicReference<>();
    private final AtomicReference<String> traVe = new AtomicReference<>();
    private final AtomicReference<Integer> maHttp = new AtomicReference<>(200);
    private MoHinhChuanOpenAi client;

    @BeforeEach
    void batServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", ex -> {
            yeuCau.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] b = traVe.get().getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(maHttp.get(), b.length);
            try (OutputStream o = ex.getResponseBody()) {
                o.write(b);
            }
        });
        server.start();
        var cauHinh = new TroLyAiProperties("http://127.0.0.1:" + server.getAddress().getPort() + "/", 45, 2, 3, "Nội tổng quát", 6, 256, 0.3);
        client = new MoHinhChuanOpenAi(new AiModelHttp(cauHinh));
    }

    @AfterEach
    void tatServer() {
        server.stop(0);
    }

    private static final List<Map<String, Object>> CONG_CU = List.of(Map.of("type", "function",
            "function", Map.of("name", "goi_y_khoa", "parameters", Map.of("type", "object"))));

    @Test
    void guiToolsVaDocToolCalls() {
        traVe.set("""
                {"choices":[{"message":{"role":"assistant","content":null,"tool_calls":[{"id":"call_1","type":"function",
                 "function":{"name":"goi_y_khoa","arguments":"{\\"trieu_chung\\": \\"đau họng\\"}"}}]},"finish_reason":"tool_calls"}]}""");
        var ph = client.goi(List.of(new TinNhanMoHinh("system", "Bạn là trợ lý"), new TinNhanMoHinh("user", "Tôi bị đau họng")),
                CONG_CU, 256, 0.3, Duration.ofSeconds(5));
        assertThat(ph.noiDung()).isEmpty();
        assertThat(ph.goiCongCu()).containsExactly(new GoiCongCu("call_1", "goi_y_khoa", "{\"trieu_chung\": \"đau họng\"}"));
        assertThat(yeuCau.get()).contains("\"tools\"").contains("\"max_tokens\":256").contains("Tôi bị đau họng")
                .contains("\"thoi_gian_toi_da_s\":5.0"); // ai-model bỏ việc khi backend thôi chờ
    }

    @Test
    void guiLaiKetQuaCongCuDungChuanOpenAi() {
        traVe.set("{\"choices\":[{\"message\":{\"content\":\"<think>x</think> Bạn nên khám khoa Tai Mũi Họng. \"}}]}");
        var ph = client.goi(List.of(new TinNhanMoHinh("user", "đau họng"),
                TinNhanMoHinh.troLyGoi("", List.of(new GoiCongCu("call_1", "goi_y_khoa", "{}"))),
                TinNhanMoHinh.ketQuaCongCu("call_1", "Khoa gợi ý: 5: Tai Mũi Họng")), List.of(), 256, 0.3, Duration.ofSeconds(5));
        assertThat(ph.noiDung()).isEqualTo("Bạn nên khám khoa Tai Mũi Họng.");
        assertThat(ph.goiCongCu()).isEmpty();
        assertThat(yeuCau.get()).contains("\"tool_call_id\":\"call_1\"").contains("\"role\":\"tool\"")
                .contains("\"tool_calls\":[{").doesNotContain("\"tools\"");
    }

    @Test
    void loiHttpHoacRongHoacHetGioThanhLoiMoHinh() {
        maHttp.set(500);
        traVe.set("{}");
        assertThatThrownBy(() -> client.goi(List.of(new TinNhanMoHinh("user", "hi")), List.of(), 10, 0.3, Duration.ofSeconds(5)))
                .isInstanceOf(LoiMoHinh.class).hasMessageContaining("HTTP 500");
        maHttp.set(200);
        traVe.set("{\"choices\":[{\"message\":{\"content\":\"<think>x</think>\"}}]}");
        assertThatThrownBy(() -> client.goi(List.of(new TinNhanMoHinh("user", "hi")), List.of(), 10, 0.3, Duration.ofSeconds(5)))
                .isInstanceOf(LoiMoHinh.class).hasMessageContaining("rỗng");
        assertThatThrownBy(() -> client.goi(List.of(new TinNhanMoHinh("user", "hi")), List.of(), 10, 0.3, Duration.ZERO))
                .isInstanceOf(LoiMoHinh.class).hasMessageContaining("Hết thời gian");
    }
}
