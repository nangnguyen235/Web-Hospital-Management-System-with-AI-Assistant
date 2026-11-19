package vn.nhom6.his.trolyai.chatbot.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.trolyai.chatbot.dto.ChatbotDto;
import vn.nhom6.his.trolyai.chung.services.TinNhanMoHinh;

/** Luật cấp cứu, gợi ý khoa theo từ khóa và khung prompt của AI 1 (BR-23) — không cần Spring. */
class PhanTichCauHoiTest {

    /** Giống dữ liệu mẫu (them_du_lieu_mau.py). */
    static final List<KhoaTroLy> KHOA = List.of(
            new KhoaTroLy(1, "Nội tổng quát", "sốt, mệt mỏi, đau đầu, tăng huyết áp, tiểu đường"),
            new KhoaTroLy(2, "Ngoại tổng quát", "đau bụng, khối u, vết thương, thoát vị"),
            new KhoaTroLy(3, "Nhi", "trẻ sốt, ho, tiêu chảy, biếng ăn, phát ban"),
            new KhoaTroLy(4, "Sản phụ khoa", "khám thai, rối loạn kinh nguyệt, đau bụng dưới"),
            new KhoaTroLy(5, "Tai Mũi Họng", "đau họng, ù tai, nghẹt mũi, viêm xoang"),
            new KhoaTroLy(9, "Tim mạch", "đau ngực, khó thở, hồi hộp, tăng huyết áp"));

    @ParameterizedTest
    @ValueSource(strings = {"Bố tôi tự nhiên khó thở, môi tím tái", "Mẹ tôi vừa NGẤT trong nhà tắm", "con tôi sốt cao co giật",
            "toi bi kho tho tu sang", "ong toi meo mieng, noi kho", "Tôi đau thắt ngực lan ra tay trái", "Tôi muốn tự tử"})
    void nhanRaCapCuu(String cau) {
        assertThat(NhanDienCapCuu.laCapCuu(cau)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Tôi bị nghẹt mũi, ngạt mũi về đêm", "Bạn liệt kê các khoa giúp tôi", "tu tu toi se dat lich",
            "Làm sao tìm tài liệu hướng dẫn?", "Tôi bị đau họng 3 ngày"})
    void khongNhamCapCuu(String cau) {
        assertThat(NhanDienCapCuu.laCapCuu(cau)).isFalse();
    }

    @Test
    void tuKhoaDaiHonThang() {
        assertThat(GoiYKhoaService.khop(KHOA, "Tôi bị đau bụng dưới mỗi kỳ kinh")).map(KhoaTroLy::tenKhoa).contains("Sản phụ khoa");
        assertThat(GoiYKhoaService.khop(KHOA, "Tôi đau bụng quanh rốn")).map(KhoaTroLy::tenKhoa).contains("Ngoại tổng quát");
    }

    @Test
    void khopTronChuKhongNhamTuNgan() {
        // "ho" (Nhi) không được khớp "hồ sơ", "họ tên"
        assertThat(GoiYKhoaService.khop(KHOA, "Làm sao thêm hồ sơ và họ tên người thân?")).isEmpty();
        assertThat(GoiYKhoaService.khop(KHOA, "Bé nhà tôi bị ho về đêm")).map(KhoaTroLy::tenKhoa).contains("Nhi");
        // Câu không dấu: so bản bỏ dấu, bỏ từ khóa quá ngắn
        assertThat(GoiYKhoaService.khop(KHOA, "toi bi dau hong, nuot vuong")).map(KhoaTroLy::tenKhoa).contains("Tai Mũi Họng");
        assertThat(GoiYKhoaService.khop(KHOA, "cach tao ho so the nao")).isEmpty();
    }

    @Test
    void trieuChungChung() {
        assertThat(GoiYKhoaService.coTrieuChungChung("Tôi thấy trong người không khỏe")).isTrue();
        assertThat(GoiYKhoaService.coTrieuChungChung("toi bi chong mat")).isTrue();
        assertThat(GoiYKhoaService.coTrieuChungChung("Thanh toán bằng cách nào?")).isFalse();
        assertThat(GoiYKhoaService.coTrieuChungChung("benh vien o dau")).isFalse();
    }

    @Test
    void khungPromptKhopDuLieuTrain() {
        String s = ChatbotService.heThong(List.of("Nhi", "Tai Mũi Họng"), null, List.of());
        assertThat(s).startsWith("Bạn là Trợ lý AI của bệnh viện TheHos")
                .endsWith("Danh sách khoa: Nhi; Tai Mũi Họng\nKhoa gợi ý: Chưa xác định\nTài liệu tham khảo:\n(không có)");
        assertThat(ChatbotService.heThong(List.of("Nhi"), "Nhi", List.of("Đoạn 1", "Đoạn 2")))
                .endsWith("Khoa gợi ý: Nhi\nTài liệu tham khảo:\n- Đoạn 1\n- Đoạn 2");
    }

    @Test
    void taoTinNhanCheThongTinCaNhanVaGiuThuTu() {
        var lichSu = List.of(new ChatbotDto.TinNhan(1, 1, false, "Email tôi là a.b@gmail.com", LocalDateTime.now()),
                new ChatbotDto.TinNhan(2, 2, true, "Bạn không cần gửi email.", LocalDateTime.now()));
        List<TinNhanMoHinh> ds = ChatbotService.taoTinNhan(KHOA, Optional.of(KHOA.get(4)), lichSu,
                "Tôi bị đau họng, SĐT 0912 345 678, CCCD 001203004567");
        assertThat(ds).extracting(TinNhanMoHinh::role).containsExactly("system", "user", "assistant", "user");
        assertThat(ds.getFirst().content()).contains("Khoa gợi ý: Tai Mũi Họng");
        assertThat(ds.get(1).content()).isEqualTo("Email tôi là [đã ẩn]");
        assertThat(ds.getLast().content()).isEqualTo("Tôi bị đau họng, SĐT [đã ẩn], CCCD [đã ẩn]");
    }
}
