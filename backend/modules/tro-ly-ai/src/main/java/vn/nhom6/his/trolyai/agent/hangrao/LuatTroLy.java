package vn.nhom6.his.trolyai.agent.hangrao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/**
 * Từ khóa của luật BR-23, đọc một lần từ {@code classpath:tro-ly-ai/luat.json}. Cùng một file với
 * {@code ai/huan-luyen/luat_backend.py} (sinh dữ liệu train) — đổi luật chỉ sửa file JSON, không còn chép tay hai nơi.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LuatTroLy(
        /* Cấp cứu, so trên câu có dấu (chữ thường, NFC). */
        List<String> capCuuCoDau,
        /* Cấp cứu, so trên câu đã bỏ dấu — chỉ cụm không nhầm nghĩa khi mất dấu. */
        List<String> capCuuKhongDau,
        /* Có các từ này mà không khớp khoa nào → khoa mặc định. */
        List<String> trieuChungChung,
        List<String> trieuChungChungKhongDau,
        /* Câu không dấu: bỏ từ khóa ngắn hơn số ký tự này ("ho" sẽ khớp nhầm "ho so" = hồ sơ). */
        int doDaiToiThieuKhongDau,
        /* Chế độ luật (ai-model lỗi): ý định → cụm từ (có dấu và không dấu), xét theo thứ tự khai báo. */
        Map<String, List<String>> yDinh) {

    static final String DUONG_DAN = "/tro-ly-ai/luat.json";
    public static final LuatTroLy LUAT = doc();

    private static LuatTroLy doc() {
        try (InputStream in = LuatTroLy.class.getResourceAsStream(DUONG_DAN)) {
            if (in == null) {
                throw new IllegalStateException("Thiếu " + DUONG_DAN + " trong classpath");
            }
            return JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build()
                    .readValue(in, LuatTroLy.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
