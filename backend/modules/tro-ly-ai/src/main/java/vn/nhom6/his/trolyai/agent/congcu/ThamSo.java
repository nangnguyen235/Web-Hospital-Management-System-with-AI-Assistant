package vn.nhom6.his.trolyai.agent.congcu;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;

/** Đọc tham số mô hình đưa ({@code function.arguments}) theo kiểu; sai thì ném {@link ThamSoSai}. Chuỗi rỗng = không có. */
public record ThamSo(Map<String, Object> giaTri) {

    public ThamSo {
        giaTri = giaTri == null ? Map.of() : giaTri;
    }

    public Optional<String> chuoi(String ten, int doDaiToiDa) {
        Object v = giaTri.get(ten);
        if (v == null) {
            return Optional.empty();
        }
        if (!(v instanceof String s)) {
            throw new ThamSoSai(ten + " phải là chuỗi");
        }
        String t = s.strip();
        if (t.length() > doDaiToiDa) {
            throw new ThamSoSai(ten + " dài quá " + doDaiToiDa + " ký tự");
        }
        return t.isEmpty() ? Optional.empty() : Optional.of(t);
    }

    public String chuoiBatBuoc(String ten, int doDaiToiDa) {
        return chuoi(ten, doDaiToiDa).orElseThrow(() -> new ThamSoSai("thiếu " + ten));
    }

    /** Nhận số nguyên hoặc chuỗi số (mô hình nhỏ hay đưa "3" thay vì 3). */
    public Optional<Long> so(String ten) {
        Object v = giaTri.get(ten);
        if (v == null || (v instanceof String s && s.isBlank())) {
            return Optional.empty();
        }
        if (v instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())) {
            return Optional.of(n.longValue());
        }
        if (v instanceof String s) {
            try {
                return Optional.of(Long.parseLong(s.strip()));
            } catch (NumberFormatException e) {
                throw new ThamSoSai(ten + " phải là số nguyên");
            }
        }
        throw new ThamSoSai(ten + " phải là số nguyên");
    }

    /** Ngày dạng YYYY-MM-DD. */
    public Optional<LocalDate> ngay(String ten) {
        return chuoi(ten, 10).map(s -> {
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                throw new ThamSoSai(ten + " phải có dạng YYYY-MM-DD");
            }
        });
    }

    public <E extends Enum<E>> Optional<E> enumTuyChon(String ten, Class<E> kieu) {
        return chuoi(ten, 40).map(s -> {
            try {
                return Enum.valueOf(kieu, s.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new ThamSoSai(ten + " không hợp lệ: " + s);
            }
        });
    }
}
