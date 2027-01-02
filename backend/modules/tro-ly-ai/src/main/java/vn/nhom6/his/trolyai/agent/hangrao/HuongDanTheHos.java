package vn.nhom6.his.trolyai.agent.hangrao;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;
import vn.nhom6.his.shared.kernel.util.VanBan;
import vn.nhom6.his.trolyai.rag.services.KienThucClient.DoanKienThuc;

/** Chỉ trích nguyên đoạn hướng dẫn thủ tục công khai khi toàn câu khớp một ý định. */
public enum HuongDanTheHos {
    THANH_TOAN("Thanh toán và phí", "Hình thức thanh toán",
            "(?:benh vien |thehos )?(?:nhan |ho tro )?(?:nhung |cac )?(?:hinh thuc|phuong thuc) thanh toan(?: nao| gi)?"),
    HUY("Thanh toán và phí", "Phiếu đã thanh toán",
            "(?:lo )?(?:dat nham (?:ngay|lich) (?:thi )?)?(?:co |co the )?huy (?:phieu |lich )?(?:va )?(?:lay lai tien|hoan tien)(?: duoc)?(?: khong)?"),
    BAO_HIEM("Thanh toán và phí", "Hệ thống đặt khám",
            "(?:co (?:the )?)?(?:bao hiem y te|bhyt)(?: co duoc (?:giam tien kham|giam phi|ap dung))?(?: khong)?"),
    SO_THU_TU("Giờ khám và ngày đến khám", "Số thứ tự",
            "(?:theo doi |xem )?so (?:thu tu|dang (?:duoc )?goi)(?: thi)?(?: xem)? o dau"),
    TAI_QUAY("Giờ khám và ngày đến khám", "Khách không đặt trước",
            "(?:nguoi (?:cao|lon) tuoi )?(?:khong (?:biet )?dat (?:lich |kham )?(?:online|truoc) (?:thi )?)?(?:co the )?den (?:benh vien|quay) (?:dat lich |kham )?(?:co )?duoc (?:kham )?khong"),
    TIM_HO_SO("Tài khoản và hồ sơ", "Tìm lại hồ sơ",
            "(?:cach )?tim lai ho so(?: kham)?(?: tai quay)?|ho so(?: kham)?(?: truoc day)?(?: cua toi)? (?:bi )?mat (?:co )?(?:tim|lay) lai (?:duoc )?khong"),
    NHAC_THUOC("Sau khi khám", "Mục Nhắc uống thuốc",
            "(?:cach|huong dan) (?:bat |dat )?nhac (?:uong )?thuoc|(?:hay )?quen uong thuoc thehos co (?:giup|nhac) (?:duoc )?khong"),
    LICH_SU("Sau khi khám", "Mục Lịch sử khám bệnh",
            "(?:lam sao |cach )?xem lai (?:chan doan va )?don thuoc(?: cua bac si)?(?: o dau)?"),
    DAT_LICH("Đặt lịch khám", "Quy trình đặt khám",
            "(?:chua biet cach|cach|huong dan|lam sao de) dat (?:lich )?kham(?: online| truc tuyen)?|dat (?:lich )?kham (?:nhu the nao|the nao|lam sao)"),
    PHI("Thanh toán và phí", "Tiền mỗi lượt",
            "phi dat (?:lich )?kham (?:la )?bao nhieu(?: tien)?|dat (?:lich )?kham(?: online)? co (?:ton |mat )?(?:them )?phi khong"),
    GIU_CHO("Thanh toán và phí", "Phiếu chưa thanh toán",
            "phieu(?: kham)? chua thanh toan (?:duoc )?giu cho bao lau|(?:neu )?(?:toi )?chua (?:tra tien|thanh toan)(?: ngay)? (?:thi )?lich co (?:bi )?mat khong"),
    GIO_KHAM("Giờ khám và ngày đến khám", "Giờ khám",
            "gio kham(?: benh)? (?:la )?may gio|benh vien (?:mo cua|kham) (?:luc )?may gio"),
    LAN_DAU("Giờ khám và ngày đến khám", "Khi đến khám",
            "(?:di )?kham lan dau (?:can )?mang (?:theo )?(?:giay to )?gi|den (?:benh vien|kham) (?:toi )?can (?:chuan bi|mang theo) (?:nhung )?gi"),
    XET_NGHIEM("Sau khi khám", "Xét nghiệm được chỉ định",
            "(?:xem|tra cuu) ket qua xet nghiem o dau"),
    DANH_GIA("Sau khi khám", "Đánh giá bác sĩ",
            "(?:cach|huong dan|lam sao de) danh gia bac si|danh gia bac si o dau"),
    MAT_KHAU("Tài khoản và hồ sơ", "Quên mật khẩu",
            "(?:(?:toi|minh|em) )?quen mat khau(?: (?:phai )?lam sao| thi lam the nao)?|cach lay lai mat khau"),
    DANG_KY("Tài khoản và hồ sơ", "Đăng ký",
            "(?:cach|huong dan|lam sao de) dang ky tai khoan(?: thehos)?");

    private final String muc;
    private final String dauDoan;
    private final Pattern mau;

    HuongDanTheHos(String muc, String dauDoan, String mau) {
        this.muc = muc;
        this.dauDoan = dauDoan;
        this.mau = Pattern.compile(mau);
    }

    public static Optional<HuongDanTheHos> tim(String cauHoi) {
        String cau = VanBan.boDau(VanBan.thuong(cauHoi)).replaceAll("[,.?!]+", " ").strip()
                .replaceAll("\\s+", " ")
                .replaceFirst("^(?:toi|minh|em) (?:muon )?", "")
                .replaceFirst(" (?:chi giup toi|giup minh|giup em|voi a)$", "");
        return Arrays.stream(values()).filter(h -> h.mau.matcher(cau).matches()).findFirst();
    }

    public Optional<String> trich(DoanKienThuc d) {
        if (!"CONG_KHAI".equals(d.phamVi()) || !"huong-dan-thehos".equals(d.taiLieu()) || !muc.equals(d.tieuDe())) {
            return Optional.empty();
        }
        return Arrays.stream(d.noiDung().split("\\R\\s*\\R")).map(String::strip)
                .filter(s -> s.startsWith(dauDoan)).findFirst();
    }
}
