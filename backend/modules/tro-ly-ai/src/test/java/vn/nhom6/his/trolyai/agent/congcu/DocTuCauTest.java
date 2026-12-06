package vn.nhom6.his.trolyai.agent.congcu;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;
import vn.nhom6.his.trolyai.agent.congcu.DocTuCau.KhoangNgay;
import vn.nhom6.his.trolyai.agent.hangrao.LuatTroLyTest;

/**
 * Khoảng ngày, tên khoa trong câu bệnh nhân (BR-23). Bộ câu {@code luat-mau/doc-tu-cau.jsonl} dùng chung với
 * {@code ai/huan-luyen/test_luat_backend.py} — bản Python ({@code luat_backend.khoang_ngay}, {@code khoa_trong_cau}) để
 * chấm mức hệ thống phải cho cùng kết quả. Câu lấy từ các lỗi tham số của bộ đánh giá train lần 3.
 */
class DocTuCauTest {

    private static final JsonMapper JSON = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build();

    /** Dòng có {@code homNay} là ca ngày; dòng còn lại là ca khoa ({@code khoaId} null = không nhận ra khoa nào). */
    record Mau(String cau, LocalDate homNay, LocalDate tu, LocalDate den, Integer khoaId) {
        @Override
        public String toString() {
            return cau;
        }
    }

    static List<Mau> cauMau() throws IOException {
        try (InputStream in = DocTuCauTest.class.getResourceAsStream("/luat-mau/doc-tu-cau.jsonl")) {
            assertThat(in).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank())
                    .map(l -> JSON.readValue(l, Mau.class)).toList();
        }
    }

    static List<Mau> caNgay() throws IOException {
        return cauMau().stream().filter(m -> m.homNay() != null).toList();
    }

    static List<Mau> caKhoa() throws IOException {
        return cauMau().stream().filter(m -> m.homNay() == null).toList();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("caNgay")
    void khoangNgayTrongCau(Mau m) {
        Optional<KhoangNgay> kq = DocTuCau.khoangNgay(m.cau(), m.homNay());
        if (m.tu() == null) {
            assertThat(kq).isEmpty();
        } else {
            assertThat(kq).contains(new KhoangNgay(m.tu(), m.den()));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("caKhoa")
    void khoaTrongCau(Mau m) {
        assertThat(DocTuCau.khoa(m.cau(), LuatTroLyTest.KHOA)).isEqualTo(Optional.ofNullable(m.khoaId()));
    }
}
