package vn.nhom6.his.trolyai.agent.congcu;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.shared.kernel.util.VanBan;

/**
 * Đọc bằng luật những gì bệnh nhân NÓI RÕ trong câu — khoảng ngày ("hôm nay", "tuần sau", "thứ ba tuần này", "cuối tuần",
 * "15/12") và tên khoa — để ghi đè tham số mô hình đưa (BR-23). Đo trên bộ đánh giá: mô hình 1,5B chọn đúng công cụ
 * nhưng hay tính sai ngày (lệch 1–3 ngày) và đôi khi đọc nhầm id khoa; luật thì luôn đúng với các cụm này. Câu không có
 * cụm nào khớp thì giữ tham số của mô hình. Cách tính ngày giống {@code thoi_gian()} của {@code ai/huan-luyen/sinh_du_lieu.py}
 * (tuần bắt đầu Thứ 2): "tuần này" = hôm nay → Chủ nhật, "tuần sau" = Thứ 2 → Chủ nhật tuần sau, "cuối tuần" = Thứ 7
 * (hoặc hôm nay) → Chủ nhật, "thứ X tuần này" đã qua thì sang tuần sau.
 */
final class DocTuCau {

    record KhoangNgay(LocalDate tu, LocalDate den) {
    }

    private static final Mau CO_DAU = new Mau(false);
    private static final Mau KHONG_DAU = new Mau(true);
    private static final Pattern NGAY_SO = Pattern.compile("(?<![\\d/])(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?(?![\\d/])");
    private static final Map<String, DayOfWeek> THU = Map.ofEntries(
            Map.entry("hai", DayOfWeek.MONDAY), Map.entry("2", DayOfWeek.MONDAY),
            Map.entry("ba", DayOfWeek.TUESDAY), Map.entry("3", DayOfWeek.TUESDAY),
            Map.entry("tư", DayOfWeek.WEDNESDAY), Map.entry("tu", DayOfWeek.WEDNESDAY), Map.entry("4", DayOfWeek.WEDNESDAY),
            Map.entry("năm", DayOfWeek.THURSDAY), Map.entry("nam", DayOfWeek.THURSDAY), Map.entry("5", DayOfWeek.THURSDAY),
            Map.entry("sáu", DayOfWeek.FRIDAY), Map.entry("sau", DayOfWeek.FRIDAY), Map.entry("6", DayOfWeek.FRIDAY),
            Map.entry("bảy", DayOfWeek.SATURDAY), Map.entry("bay", DayOfWeek.SATURDAY), Map.entry("7", DayOfWeek.SATURDAY));

    private DocTuCau() {
    }

    /** Khoảng ngày bệnh nhân nêu trong câu; không có thì rỗng. Câu có dấu so cụm có dấu, câu không dấu so bản bỏ dấu. */
    static Optional<KhoangNgay> khoangNgay(String cau, LocalDate homNay) {
        if (cau == null || cau.isBlank()) {
            return Optional.empty();
        }
        String t = VanBan.thuong(cau);
        Mau m = VanBan.coDau(t) ? CO_DAU : KHONG_DAU;
        if (!m.coDau) {
            t = VanBan.boDau(t);
        }
        Optional<LocalDate> ngaySo = ngaySo(t, homNay);
        if (ngaySo.isPresent()) {
            return ngaySo.map(d -> new KhoangNgay(d, d));
        }
        LocalDate thu2 = homNay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate cn = thu2.plusDays(6);
        Matcher thu = m.thu.matcher(t);
        if (thu.find()) {
            DayOfWeek d = thu.group(1) != null ? THU.get(thu.group(1)) : DayOfWeek.SUNDAY;
            LocalDate ngay = thu2.plusDays(d.getValue() - 1L);
            boolean tuanSau = thu.group(3) != null && !thu.group(3).equals(m.nay);
            if (tuanSau || ngay.isBefore(homNay)) {
                ngay = ngay.plusWeeks(1);
            }
            return Optional.of(new KhoangNgay(ngay, ngay));
        }
        if (m.cuoiTuanSau.matcher(t).find()) {
            return Optional.of(new KhoangNgay(cn.plusDays(6), cn.plusDays(7)));
        }
        if (m.cuoiTuan.matcher(t).find()) {
            LocalDate t7 = cn.minusDays(1);
            return Optional.of(new KhoangNgay(t7.isBefore(homNay) ? homNay : t7, cn));
        }
        if (m.tuanSau.matcher(t).find()) {
            return Optional.of(new KhoangNgay(cn.plusDays(1), cn.plusDays(7)));
        }
        if (m.tuanNay.matcher(t).find()) {
            return Optional.of(new KhoangNgay(homNay, cn));
        }
        int cong = m.ngayKia.matcher(t).find() ? 2 : m.ngayMai.matcher(t).find() ? 1 : m.homNay.matcher(t).find() ? 0 : -1;
        return cong < 0 ? Optional.empty() : Optional.of(new KhoangNgay(homNay.plusDays(cong), homNay.plusDays(cong)));
    }

    /**
     * Id khoa duy nhất có TÊN xuất hiện trọn chữ trong câu. Tên nằm trong tên khoa khác cũng khớp ("mat" trong "rang ham mat"
     * khi câu không dấu) thì lấy khoa tên dài hơn; câu nêu hai khoa khác nhau thì rỗng (để mô hình hỏi lại).
     */
    static Optional<Integer> khoa(String cau, List<KhoaTroLy> dsKhoa) {
        if (cau == null || cau.isBlank()) {
            return Optional.empty();
        }
        String t = VanBan.thuong(cau);
        boolean coDau = VanBan.coDau(t);
        String k = VanBan.boDau(t);
        List<KhoaTroLy> khop = new ArrayList<>();
        for (KhoaTroLy khoa : dsKhoa) {
            String ten = VanBan.thuong(khoa.tenKhoa());
            if (coDau ? VanBan.chuaCum(t, ten) : VanBan.chuaCum(k, VanBan.boDau(ten))) {
                khop.add(khoa);
            }
        }
        List<KhoaTroLy> conLai = khop.stream().filter(a -> khop.stream().noneMatch(b -> b != a
                && tenBoDau(b).length() > tenBoDau(a).length() && VanBan.chuaCum(tenBoDau(b), tenBoDau(a)))).toList();
        return conLai.size() == 1 ? Optional.of(conLai.getFirst().id()) : Optional.empty();
    }

    private static String tenBoDau(KhoaTroLy khoa) {
        return VanBan.boDau(VanBan.thuong(khoa.tenKhoa()));
    }

    /** "15/12" hoặc "15/12/2026"; thiếu năm mà ngày đã qua thì hiểu là năm sau. Ngày không có thật thì bỏ qua. */
    private static Optional<LocalDate> ngaySo(String t, LocalDate homNay) {
        Matcher m = NGAY_SO.matcher(t);
        if (!m.find()) {
            return Optional.empty();
        }
        try {
            int ngay = Integer.parseInt(m.group(1));
            int thang = Integer.parseInt(m.group(2));
            if (m.group(3) != null) {
                return Optional.of(LocalDate.of(Integer.parseInt(m.group(3)), thang, ngay));
            }
            LocalDate d = LocalDate.of(homNay.getYear(), thang, ngay);
            return Optional.of(d.isBefore(homNay) ? d.plusYears(1) : d);
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    /** Bộ mẫu viết một lần bằng chữ có dấu; bản không dấu sinh bằng {@link VanBan#boDau}. */
    private static final class Mau {
        private static final String DAU_CHU = "(?<![\\p{L}\\p{N}])";
        private static final String CUOI_CHU = "(?![\\p{L}\\p{N}])";
        /** "lần thứ hai", "đứa thứ ba"… là số thứ tự, không phải ngày trong tuần (= _KHONG_PHAI_THU_TU của luat_backend.py). */
        private static final String KHONG_PHAI_THU_TU =
                "(?<!lần\\s)(?<!người\\s)(?<!đứa\\s)(?<!bé\\s)(?<!cháu\\s)(?<!đợt\\s)(?<!tầng\\s)(?<!tháng\\s)(?<!tuần\\s)";

        final boolean coDau;
        final String nay;
        final Pattern thu;
        final Pattern cuoiTuanSau;
        final Pattern cuoiTuan;
        final Pattern tuanSau;
        final Pattern tuanNay;
        final Pattern ngayKia;
        final Pattern ngayMai;
        final Pattern homNay;

        Mau(boolean boDau) {
            this.coDau = !boDau;
            this.nay = chu("này", boDau);
            this.thu = mau(KHONG_PHAI_THU_TU + "(?:thứ\\s*(hai|ba|tư|năm|sáu|bảy|[2-7])|(chủ\\s*nhật))" + CUOI_CHU
                    + "(?:\\s*tuần\\s*(này|sau|tới))?", boDau);
            this.cuoiTuanSau = mau("cuối\\s*tuần\\s*(?:sau|tới)", boDau);
            this.cuoiTuan = mau("cuối\\s*tuần", boDau);
            this.tuanSau = mau("tuần\\s*(?:sau|tới)", boDau);
            this.tuanNay = mau("tuần\\s*này", boDau);
            this.ngayKia = mau("ngày\\s*(?:kia|mốt)", boDau);
            this.ngayMai = mau("(?:ngày|sáng|chiều)\\s*mai", boDau);
            this.homNay = mau("hôm\\s*nay", boDau);
        }

        private static String chu(String s, boolean boDau) {
            return boDau ? VanBan.boDau(s) : s;
        }

        private static Pattern mau(String regex, boolean boDau) {
            return Pattern.compile(DAU_CHU + chu(regex, boDau) + CUOI_CHU);
        }
    }
}
