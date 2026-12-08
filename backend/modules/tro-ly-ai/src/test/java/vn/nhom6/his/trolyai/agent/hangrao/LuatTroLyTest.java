package vn.nhom6.his.trolyai.agent.hangrao;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.trolyai.agent.services.GoiYKhoaService;

/**
 * Luật cấp cứu, gợi ý khoa theo từ khóa, ý định của chế độ luật (BR-23) — không cần Spring. Bộ câu
 * {@code luat-mau/cau.jsonl} và khoa mẫu {@code luat-mau/khoa-mau.json} dùng chung với
 * {@code ai/huan-luyen/test_luat_backend.py}: luật Java và bản Python (sinh dữ liệu train) phải cho cùng kết quả.
 */
public class LuatTroLyTest {

    private static final JsonMapper JSON = JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build();

    /** 10 khoa của dữ liệu mẫu (dev + production), đúng thứ tự trong file. */
    public static final List<KhoaTroLy> KHOA = khoaMau();

    /** Một dòng của cau.jsonl: kết quả mong đợi của ba luật cho câu {@code cau}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MauCau(String cau, boolean capCuu, String khoa, boolean trieuChungChung, String ghiChu) {
        @Override
        public String toString() {
            return cau + " (" + ghiChu + ")";
        }
    }

    static InputStream mo(String duongDan) {
        InputStream in = LuatTroLyTest.class.getResourceAsStream(duongDan);
        assertThat(in).as(duongDan).isNotNull();
        return in;
    }

    @SuppressWarnings("unchecked")
    private static List<KhoaTroLy> khoaMau() {
        try (InputStream in = mo("/luat-mau/khoa-mau.json")) {
            var ds = new ArrayList<KhoaTroLy>();
            JSON.readValue(in, LinkedHashMap.class).forEach((ten, tuKhoa) -> ds.add(new KhoaTroLy(ds.size() + 1, (String) ten, (String) tuKhoa)));
            return List.copyOf(ds);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<MauCau> cauMau() throws IOException {
        try (InputStream in = mo("/luat-mau/cau.jsonl")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank())
                    .map(l -> JSON.readValue(l, MauCau.class)).toList();
        }
    }

    @ParameterizedTest
    @MethodSource("cauMau")
    void luatKhopBoCauMauDungChung(MauCau m) {
        assertThat(NhanDienCapCuu.laCapCuu(m.cau())).as("cấp cứu").isEqualTo(m.capCuu());
        assertThat(GoiYKhoaService.khop(KHOA, m.cau()).map(KhoaTroLy::tenKhoa).orElse(null)).as("khoa").isEqualTo(m.khoa());
        assertThat(GoiYKhoaService.coTrieuChungChung(m.cau())).as("triệu chứng chung").isEqualTo(m.trieuChungChung());
    }

    @Test
    void yDinhCheDoLuatTheoThuTuKhaiBao() {
        assertThat(CheDoLuat.yDinh("Cho tôi xem đơn thuốc")).isEqualTo("DON_THUOC");
        assertThat(CheDoLuat.yDinh("cho toi xem don thuoc")).isEqualTo("DON_THUOC");
        assertThat(CheDoLuat.yDinh("Hôm nay mấy giờ tôi phải uống thuốc? nhắc thuốc")).isEqualTo("NHAC_THUOC");
        assertThat(CheDoLuat.yDinh("Tôi có cần tái khám không?")).isEqualTo("THEO_DOI");
        assertThat(CheDoLuat.yDinh("Số thứ tự của tôi là bao nhiêu")).isEqualTo("PHIEU_KHAM");
        assertThat(CheDoLuat.yDinh("Xem lại lịch sử khám")).isEqualTo("LICH_SU_KHAM");
        assertThat(CheDoLuat.yDinh("Khoa Nhi tuần này còn lịch không")).isEqualTo("TIM_LICH");
        assertThat(CheDoLuat.yDinh("Chào bạn")).isNull();
    }
}
