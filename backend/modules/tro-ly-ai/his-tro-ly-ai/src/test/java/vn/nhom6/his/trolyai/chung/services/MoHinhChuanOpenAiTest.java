package vn.nhom6.his.trolyai.chung.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Gọi đúng endpoint chuẩn OpenAI mà Ollama/Gemini cung cấp; lỗi HTTP đổi thành LoiMoHinh để bên gọi dự phòng. */
class MoHinhChuanOpenAiTest {

    private MockRestServiceServer server;
    private MoHinhChuanOpenAi client;

    @BeforeEach
    void taoClient() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ai-model:11434/v1");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MoHinhChuanOpenAi(builder.build(), "thehos-chatbot", "Mô hình nội bộ");
    }

    @Test
    void guiDungDinhDangVaDocCauTraLoi() {
        server.expect(requestTo("http://ai-model:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.model").value("thehos-chatbot"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].content").value("Tôi bị đau họng"))
                .andExpect(jsonPath("$.max_tokens").value(384))
                .andExpect(jsonPath("$.stream").value(false))
                .andRespond(withSuccess("""
                        {"choices":[{"index":0,"message":{"role":"assistant",
                         "content":"<think>nghĩ</think>  Bạn nên khám khoa Tai Mũi Họng. "}}]}""", MediaType.APPLICATION_JSON));

        String tl = client.traLoi(List.of(new TinNhanMoHinh("system", "Bạn là trợ lý"), new TinNhanMoHinh("user", "Tôi bị đau họng")),
                384, 0.3);

        assertThat(tl).isEqualTo("Bạn nên khám khoa Tai Mũi Họng.");
        server.verify();
    }

    @Test
    void khongGioiHanTokenThiKhongGuiMaxTokens() {
        server.expect(requestTo("http://ai-model:11434/v1/chat/completions"))
                .andExpect(jsonPath("$.max_tokens").doesNotExist())
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}", MediaType.APPLICATION_JSON));
        assertThat(client.traLoi(List.of(new TinNhanMoHinh("user", "hi")), null, 0.3)).isEqualTo("OK");
    }

    @Test
    void loiHttpHoacPhanHoiRongThanhLoiMoHinh() {
        server.expect(requestTo("http://ai-model:11434/v1/chat/completions")).andRespond(withServerError());
        assertThatThrownBy(() -> client.traLoi(List.of(new TinNhanMoHinh("user", "hi")), 10, 0.3))
                .isInstanceOf(MoHinhChuanOpenAi.LoiMoHinh.class).hasMessageContaining("HTTP 500");

        server.reset();
        server.expect(requestTo("http://ai-model:11434/v1/chat/completions"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"<think>x</think>\"}}]}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.traLoi(List.of(new TinNhanMoHinh("user", "hi")), 10, 0.3))
                .isInstanceOf(MoHinhChuanOpenAi.LoiMoHinh.class).hasMessageContaining("rỗng");
    }
}
