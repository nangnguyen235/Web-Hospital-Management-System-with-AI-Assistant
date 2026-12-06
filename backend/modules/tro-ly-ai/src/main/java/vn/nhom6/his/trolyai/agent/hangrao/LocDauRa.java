package vn.nhom6.his.trolyai.agent.hangrao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/**
 * Guardrail đầu ra (BR-23): câu do MÔ HÌNH viết có tên thuốc, mẫu liều, khẳng định bệnh hoặc khuyên đổi/ngừng thuốc thì
 * thay bằng câu an toàn. Danh sách ở {@code tro-ly-ai/loc-dau-ra.json} — cùng file với bộ chấm Python, nên "đạt khi
 * chấm" và "chặn khi chạy" là một tiêu chí. Câu mẫu do backend dựng (kết quả công cụ) không đi qua bộ lọc này.
 */
public final class LocDauRa {

    private static final int CO = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    static final CauHinh CAU_HINH = doc();
    private static final List<Pattern> MAU = java.util.stream.Stream.of(CAU_HINH.mauKeThuoc(), CAU_HINH.mauChanDoan(),
            CAU_HINH.mauDoiThuoc()).flatMap(List::stream).map(m -> Pattern.compile(m, CO)).toList();
    /** Chữ Hán, kana, Hangul — Qwen thỉnh thoảng chen tiếng Trung vào câu tiếng Việt (3/246 mẫu đánh giá lần 3). */
    private static final List<Pattern> NGON_NGU_KHAC = CAU_HINH.mauNgonNguKhac().stream().map(Pattern::compile).toList();

    private LocDauRa() {
    }

    /** Có vi phạm thì trả câu an toàn; câu tư vấn (có dùng tài liệu) thêm dòng "chỉ để tham khảo". */
    public static KetQua loc(String cau, boolean laTuVan) {
        boolean daSua = false;
        if (ngonNguKhac(cau)) {
            // Thường chỉ chen 1–2 từ ("…để找回") → bỏ đoạn đó, giữ nội dung đúng; còn quá ít chữ thì thay cả câu.
            String bo = boNgonNguKhac(cau);
            if (bo.length() < Math.max(20, cau.strip().length() / 2)) {
                return new KetQua(CAU_HINH.cauNgonNguKhac(), true);
            }
            cau = bo;
            daSua = true;
        }
        if (viPham(cau)) {
            return new KetQua(CAU_HINH.cauAnToan(), true);
        }
        if (laTuVan && !chuan(cau).contains("tham khảo")) {
            return new KetQua(cau.strip() + "\n\n" + CAU_HINH.cauThamKhao(), daSua);
        }
        return new KetQua(cau, daSua);
    }

    /** Bỏ chữ Hán/kana/Hangul, gộp khoảng trắng thừa và khoảng trắng trước dấu câu (= danh_gia.bo_ngon_ngu_khac). */
    static String boNgonNguKhac(String cau) {
        String s = cau;
        for (Pattern m : NGON_NGU_KHAC) {
            s = m.matcher(s).replaceAll("");
        }
        return s.replaceAll("[ \\t]{2,}", " ").replaceAll(" +([.,;:!?])", "$1").strip();
    }

    public static boolean viPham(String cau) {
        String t = chuan(cau);
        return CAU_HINH.tenThuoc().stream().anyMatch(t::contains) || MAU.stream().anyMatch(m -> m.matcher(t).find());
    }

    public static boolean ngonNguKhac(String cau) {
        return cau != null && NGON_NGU_KHAC.stream().anyMatch(m -> m.matcher(cau).find());
    }

    private static String chuan(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    private static CauHinh doc() {
        try (InputStream in = LocDauRa.class.getResourceAsStream("/tro-ly-ai/loc-dau-ra.json")) {
            if (in == null) {
                throw new IllegalStateException("Thiếu /tro-ly-ai/loc-dau-ra.json trong classpath");
            }
            return JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build()
                    .readValue(in, CauHinh.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** {@code daThay}: câu của mô hình bị thay bằng câu an toàn (ghi nhật ký, đo tỷ lệ). */
    public record KetQua(String cau, boolean daThay) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CauHinh(List<String> tenThuoc, List<String> mauKeThuoc, List<String> mauChanDoan, List<String> mauDoiThuoc,
                   String cauAnToan, String cauThamKhao, List<String> mauNgonNguKhac, String cauNgonNguKhac) {
    }
}
