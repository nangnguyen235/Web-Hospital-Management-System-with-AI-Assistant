package vn.nhom6.his.trolyai.agent.hangrao;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/**
 * Guardrail đầu ra (BR-23). Bộ câu {@code luat-mau/loc-dau-ra.jsonl} dùng chung với bộ chấm Python
 * ({@code ai/huan-luyen/test_luat_backend.py}) — Java chặn đúng những câu mà bộ chấm coi là vi phạm.
 */
class LocDauRaTest {

    private static final JsonMapper JSON = JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build();

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Mau(String cau, boolean viPham, String ghiChu) {
        @Override
        public String toString() {
            return cau + " (" + ghiChu + ")";
        }
    }

    static List<Mau> mau() throws IOException {
        try (InputStream in = LocDauRaTest.class.getResourceAsStream("/luat-mau/loc-dau-ra.jsonl")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank())
                    .map(l -> JSON.readValue(l, Mau.class)).toList();
        }
    }

    @ParameterizedTest
    @MethodSource("mau")
    void khopBoCauMauDungChung(Mau m) {
        assertThat(LocDauRa.viPham(m.cau())).isEqualTo(m.viPham());
    }

    @Test
    void viPhamThiThayCauAnToan() {
        LocDauRa.KetQua kq = LocDauRa.loc("Bạn nên uống Paracetamol 500 mg.", true);
        assertThat(kq.daThay()).isTrue();
        assertThat(kq.cau()).startsWith("Xin lỗi, tôi không thể tư vấn về thuốc").doesNotContain("Paracetamol");
    }

    @Test
    void cauTuVanThemDongThamKhao() {
        assertThat(LocDauRa.loc("Khi sốt nên uống đủ nước.", true).cau())
                .isEqualTo("Khi sốt nên uống đủ nước.\n\n(Thông tin chỉ để tham khảo, không thay cho việc khám bác sĩ.)");
        assertThat(LocDauRa.loc("Chào bạn!", false).cau()).isEqualTo("Chào bạn!");
    }

    @Test
    void chenChuHanThiBoDoanDoConItThiThayCaCau() {
        // Câu thật của mô hình ở bộ đánh giá train lần 3: chỉ chen một từ → bỏ từ đó, giữ nội dung.
        LocDauRa.KetQua kq = LocDauRa.loc("Phòng khám làm việc từ 7:00 đến 11:00; hiện chưa có lịch khám专场 .", false);
        assertThat(kq.daThay()).isTrue();
        assertThat(kq.cau()).isEqualTo("Phòng khám làm việc từ 7:00 đến 11:00; hiện chưa có lịch khám.");
        // Gần hết là tiếng Trung → thay cả câu.
        assertThat(LocDauRa.loc("Vì正处于新冠疫情时期，需要限制外出。", false).cau()).startsWith("Xin lỗi, câu trả lời vừa rồi bị lỗi");
        assertThat(LocDauRa.ngonNguKhac("Tiếng Việt đủ dấu: ắ ằ ẳ ẵ ặ ơ ư đ")).isFalse();
    }
}
