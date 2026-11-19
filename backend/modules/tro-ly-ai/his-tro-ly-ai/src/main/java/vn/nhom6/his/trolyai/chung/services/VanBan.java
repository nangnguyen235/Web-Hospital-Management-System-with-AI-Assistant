package vn.nhom6.his.trolyai.chung.services;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Chuẩn hóa tiếng Việt (có dấu / không dấu), so cụm từ trọn chữ, che thông tin cá nhân trước khi gửi mô hình. */
public final class VanBan {

    /** Chữ thay cho SĐT, CCCD, email — dữ liệu train dùng đúng chuỗi này (ai/chatbot/chuan_bi_du_lieu.py). */
    public static final String DA_AN = "[đã ẩn]";

    private static final Pattern DAU = Pattern.compile("\\p{M}+");
    private static final Pattern KHOANG_TRANG = Pattern.compile("\\s+");
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    /** 9–12 chữ số, cho phép một dấu cách/chấm/gạch giữa các số: SĐT, CCCD (rule 3 — không gửi cho LLM). */
    private static final Pattern DAY_SO = Pattern.compile("(?<!\\d)\\d(?:[ .-]?\\d){8,11}(?!\\d)");

    private VanBan() {
    }

    /** NFC, chữ thường, gộp khoảng trắng. */
    public static String thuong(String s) {
        return KHOANG_TRANG.matcher(Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
    }

    public static String boDau(String s) {
        return DAU.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("").replace('đ', 'd').replace('Đ', 'D');
    }

    public static boolean coDau(String s) {
        return !boDau(s).equals(Normalizer.normalize(s, Normalizer.Form.NFC));
    }

    /** {@code cum} xuất hiện trọn chữ trong {@code vanBan} ("ho" không khớp "họ", "hồ sơ", "hoa"). */
    public static boolean chuaCum(String vanBan, String cum) {
        if (cum.isBlank()) {
            return false;
        }
        return Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(cum) + "(?![\\p{L}\\p{N}])").matcher(vanBan).find();
    }

    public static String anThongTinCaNhan(String s) {
        return DAY_SO.matcher(EMAIL.matcher(s).replaceAll(DA_AN)).replaceAll(DA_AN);
    }
}
