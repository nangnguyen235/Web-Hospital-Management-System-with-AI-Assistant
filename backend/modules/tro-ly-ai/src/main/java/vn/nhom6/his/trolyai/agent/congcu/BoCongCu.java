package vn.nhom6.his.trolyai.agent.congcu;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.nhom6.his.shared.kernel.LoiNghiepVuException;
import vn.nhom6.his.trolyai.agent.services.HoiThoaiService.NhatKyCongCu;
import vn.nhom6.his.trolyai.chung.services.GoiCongCu;

/**
 * Danh sách trắng công cụ (BR-23): định nghĩa gửi mô hình đọc từ {@code tro-ly-ai/cong-cu.json} — cùng file với dữ liệu
 * train; khởi động mà tên trong file và các bean {@link CongCu} lệch nhau thì báo lỗi ngay. Tên lạ, tham số sai → trả mô tả
 * lỗi cho mô hình, không chạy gì.
 */
@Service
public class BoCongCu {

    private static final Logger log = LoggerFactory.getLogger(BoCongCu.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    static final List<Map<String, Object>> DINH_NGHIA = docDinhNghia();

    private final Map<String, CongCu> theoTen;

    public BoCongCu(List<CongCu> congCu) {
        this.theoTen = congCu.stream().collect(Collectors.toMap(CongCu::ten, Function.identity()));
        Set<String> trongFile = DINH_NGHIA.stream().map(BoCongCu::ten).collect(Collectors.toSet());
        if (!trongFile.equals(theoTen.keySet())) {
            throw new IllegalStateException("cong-cu.json " + trongFile + " lệch bean CongCu " + theoTen.keySet());
        }
    }

    /** Định nghĩa chuẩn OpenAI gửi kèm mỗi lần gọi mô hình. */
    public List<Map<String, Object>> dinhNghia() {
        return DINH_NGHIA;
    }

    public Optional<CongCu> lay(String ten) {
        return Optional.ofNullable(theoTen.get(ten));
    }

    /** Chạy một lời gọi của mô hình. Lỗi tham số, lỗi nghiệp vụ → kết quả báo lỗi cho mô hình; lỗi ai-model ném tiếp. */
    public ThucThi chay(GoiCongCu goi, NguCanhCongCu nc) {
        long batDau = System.nanoTime();
        CongCu cc = theoTen.get(goi.ten());
        if (cc == null) {
            return new ThucThi(KetQuaCongCu.choMoHinh("Lỗi: không có công cụ " + goi.ten()), nhatKy(goi.ten(), "LOI_THAM_SO", batDau));
        }
        try {
            Map<String, Object> thamSo = goi.thamSoJson() == null || goi.thamSoJson().isBlank() ? Map.of()
                    : JSON.readValue(goi.thamSoJson(), new TypeReference<Map<String, Object>>() {
                    });
            return new ThucThi(cc.chay(new ThamSo(thamSo), nc), nhatKy(cc.ten(), "OK", batDau));
        } catch (ThamSoSai e) {
            return new ThucThi(KetQuaCongCu.choMoHinh("Lỗi tham số: " + e.getMessage()), nhatKy(cc.ten(), "LOI_THAM_SO", batDau));
        } catch (JacksonException e) {
            return new ThucThi(KetQuaCongCu.choMoHinh("Lỗi tham số: không phải JSON"), nhatKy(cc.ten(), "LOI_THAM_SO", batDau));
        } catch (LoiNghiepVuException e) {
            log.info("Công cụ {} trả lỗi nghiệp vụ {}", cc.ten(), e.getMessage());
            return new ThucThi(KetQuaCongCu.choMoHinh("Lỗi: không lấy được dữ liệu."), nhatKy(cc.ten(), "LOI", batDau));
        }
    }

    /** Chế độ luật: backend tự gọi công cụ với tham số tự dựng. */
    public ThucThi chay(String ten, Map<String, Object> thamSo, NguCanhCongCu nc) {
        return chay(new GoiCongCu("luat", ten, JSON.writeValueAsString(thamSo)), nc);
    }

    private static NhatKyCongCu nhatKy(String ten, String trangThai, long batDau) {
        return new NhatKyCongCu(ten, trangThai, (System.nanoTime() - batDau) / 1_000_000);
    }

    @SuppressWarnings("unchecked")
    private static String ten(Map<String, Object> dn) {
        return (String) ((Map<String, Object>) dn.get("function")).get("name");
    }

    private static List<Map<String, Object>> docDinhNghia() {
        try (InputStream in = BoCongCu.class.getResourceAsStream("/tro-ly-ai/cong-cu.json")) {
            if (in == null) {
                throw new IllegalStateException("Thiếu /tro-ly-ai/cong-cu.json trong classpath");
            }
            return List.copyOf(JSON.readValue(in, new TypeReference<List<Map<String, Object>>>() {
            }));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public record ThucThi(KetQuaCongCu ketQua, NhatKyCongCu nhatKy) {
    }
}
