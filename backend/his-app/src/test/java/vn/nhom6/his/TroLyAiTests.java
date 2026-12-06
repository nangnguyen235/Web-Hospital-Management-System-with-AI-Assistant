package vn.nhom6.his;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.nhom6.his.trolyai.chung.services.GoiCongCu;
import vn.nhom6.his.trolyai.chung.services.LoiMoHinh;
import vn.nhom6.his.trolyai.chung.services.MoHinhChuanOpenAi;
import vn.nhom6.his.trolyai.chung.services.TinNhanMoHinh;
import vn.nhom6.his.trolyai.rag.services.KienThucClient;

/**
 * Trợ lý sức khỏe một agent (FR-BN-17, BR-23) với MySQL thật, mô hình và RAG giả lập (không cần ai-model): luật cấp cứu
 * chạy trước mô hình; công cụ đọc dữ liệu thật qua contracts; thẻ lấy từ CSDL; hồ sơ phải thuộc tài khoản; ai-model lỗi
 * → chế độ luật; câu kê thuốc của mô hình bị thay; đặt khám từ thẻ ghi {@code kenh_dat = CHATBOT}.
 */
@TestPropertySource(properties = {"his.tro-ly-ai.khoa-mac-dinh=Khoa Mặc Định AI", "his.vnpay.tmn-code=THUNGHIEM",
        "his.vnpay.hash-secret=BIMATVNPAYCHITHUNGHIEM0123456789"})
class TroLyAiTests extends TichHopCoSo {

    private static final AtomicInteger SO = new AtomicInteger(700);
    private static final String URL = "/api/tro-ly-ai/hoi-thoai";

    @MockitoBean
    MoHinhChuanOpenAi moHinh;

    @MockitoBean
    KienThucClient kienThuc;

    // ---------- tiện ích ----------
    private String dangKy() throws Exception {
        int n = SO.incrementAndGet();
        return dangKy("chat" + n + "@thehos.test", "095" + String.format("%07d", n), "Bệnh Nhân Chat");
    }

    private int taoHoSo(String token, String hoTen) throws Exception {
        return doc(postJson("/api/nguoi-dung/ho-so", token, """
                {"hoTen":"%s","gioiTinh":"NAM","ngaySinh":"1990-01-01"}""".formatted(hoTen)).andExpect(status().isOk()), "$.id");
    }

    private int taoKhoa(String ten, String tuKhoa) throws Exception {
        return doc(postJson("/api/danh-muc/khoa", admin(), "{\"tenKhoa\":\"%s\",\"tuKhoaTrieuChung\":\"%s\"}".formatted(ten, tuKhoa))
                .andExpect(status().isOk()), "$.id");
    }

    private int moHoiThoai(String token) throws Exception {
        return JsonPath.read(noiDung(postJson(URL, token, null).andExpect(status().isOk())), "$.id");
    }

    private void moHinhGoi(String ten, String thamSo, String... sauDo) {
        var dau = when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any()))
                .thenReturn(new MoHinhChuanOpenAi.PhanHoi("", List.of(new GoiCongCu("c1", ten, thamSo))));
        for (String cau : sauDo) {
            dau = dau.thenReturn(new MoHinhChuanOpenAi.PhanHoi(cau, List.of()));
        }
    }

    @SuppressWarnings("unchecked")
    private List<List<TinNhanMoHinh>> cacPrompt() {
        ArgumentCaptor<List<TinNhanMoHinh>> c = ArgumentCaptor.forClass(List.class);
        verify(moHinh, atLeastOnce()).goi(c.capture(), anyList(), anyInt(), anyDouble(), any());
        return c.getAllValues();
    }

    // ---------- kiểm thử ----------
    @Test
    void capCuuTraLoiNgayKhongGoiMoHinh() throws Exception {
        String bn = dangKy();
        int id = moHoiThoai(bn);
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Bố tôi đột nhiên khó thở, môi tím tái\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capCuu").value(true))
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("115")))
                .andExpect(jsonPath("$.nguon").value("QUY_TAC"));
        verify(moHinh, never()).goi(anyList(), anyList(), anyInt(), anyDouble(), any());
    }

    @Test
    void goiYKhoaTheoLuatPromptCheThongTinVaLuuThe() throws Exception {
        String khoa = "Tai Mũi Họng AI " + SO.incrementAndGet();
        int khoaId = taoKhoa(khoa, "ngứa tai kỳ lạ, ù tai kéo dài");
        String bn = dangKy();
        int id = moHoiThoai(bn);
        moHinhGoi("goi_y_khoa", "{\"trieu_chung\": \"ngứa tai kỳ lạ\"}", "Bạn nên khám khoa " + khoa + ".");

        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Tôi bị ngứa tai kỳ lạ, SĐT 0912 345 678\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traLoi.soThuTu").value(2))
                .andExpect(jsonPath("$.traLoi.noiDung").value("Bạn nên khám khoa " + khoa + "."))
                .andExpect(jsonPath("$.traLoi.the[0].loai").value("GOI_Y_KHOA"))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.khoaId").value(khoaId))
                .andExpect(jsonPath("$.nguon").value("MO_HINH_NOI_BO"));
        List<List<TinNhanMoHinh>> p = cacPrompt();
        assertThat(p.getFirst().get(1).content()).contains("Các khoa (id: tên): ").contains(khoaId + ": " + khoa)
                .contains("Hôm nay: " + LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        assertThat(p.getFirst().getLast().content()).isEqualTo("Tôi bị ngứa tai kỳ lạ, SĐT [đã ẩn]");
        assertThat(p.getLast().getLast().role()).isEqualTo("tool");
        assertThat(p.getLast().getLast().content()).startsWith("Khoa gợi ý: " + khoaId + ": " + khoa);

        // Mở lại → cùng hội thoại, thẻ được lưu cùng câu trả lời
        postJson(URL, bn, null).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.tinNhan.length()").value(2))
                .andExpect(jsonPath("$.tinNhan[1].the[0].loai").value("GOI_Y_KHOA"));
    }

    @Test
    void timLichKhamTraTheTuCsdlVaDatKhamKenhChatbot() throws Exception {
        String ad = admin();
        int n = SO.incrementAndGet();
        int khoa = taoKhoa("Tim mạch AI " + n, "hồi hộp lạ");
        int dv = doc(postJson("/api/danh-muc/dich-vu", ad,
                "{\"tenDichVu\":\"Khám tim\",\"khoaId\":%d,\"loaiDichVu\":\"KHAM_BENH\",\"gia\":200000}".formatted(khoa)), "$.id");
        int phong = doc(postJson("/api/danh-muc/phong", ad,
                "{\"tenPhong\":\"P.Tim %d\",\"khoaId\":%d,\"loaiPhong\":\"PHONG_KHAM\"}".formatted(n, khoa)), "$.id");
        int bacSi = doc(postJson("/api/nguoi-dung/admin/nhan-vien", ad, """
                {"hoTen":"BS Tim %d","email":"bstl%d@thehos.test","soDienThoai":"093%07d","matKhau":"matkhau1",
                 "gioiTinh":"NAM","loaiNhanVien":"BAC_SI","hocHam":"TS","khoaId":%d}""".formatted(n, n, n, khoa)), "$.id");
        postJson("/api/nguoi-dung/admin/nhan-vien/" + bacSi + "/truong-khoa", ad, null).andExpect(status().isOk());
        String bs = dangNhap("bstl" + n + "@thehos.test", "matkhau1");
        LocalDate maiKia = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(2);
        var taoLich = postJson("/api/lich-kham/lich", bs, """
                {"bacSiId":%d,"dichVuId":%d,"phongId":%d,"ngaySang":["%s"],"soLuotMoiKhung":2}
                """.formatted(bacSi, dv, phong, maiKia)).andExpect(status().isOk());
        int lich = doc(taoLich, "$[0].id");
        int khung = doc(taoLich, "$[0].khung[0].id");

        String bn = dangKy();
        int hoSo = taoHoSo(bn, "Người Tim " + n);
        int id = moHoiThoai(bn);
        moHinhGoi("tim_lich_kham", "{\"khoa_id\": " + khoa + ", \"buoi\": \"SANG\"}");
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Khoa tim còn lịch không?\"}")   // không nêu ngày: "tuần này" đỏ vào Thứ 7, CN
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("Đặt lịch này")))
                .andExpect(jsonPath("$.traLoi.the[0].loai").value("LICH_KHAM"))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.lich[0].lichKhamId").value(lich))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.lich[0].bacSiId").value(bacSi))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.lich[0].soChoCon").value(8));
        // Chỉ một lần gọi mô hình: thẻ có câu mẫu, không cần mô hình viết lại
        verify(moHinh).goi(anyList(), anyList(), anyInt(), anyDouble(), any());

        // Bệnh nhân bấm thẻ → luồng đặt khám có sẵn với kenhDat = CHATBOT; QUAY bị từ chối
        postJson("/api/lich-kham/dat-kham", bn, "{\"hoSoId\":%d,\"khungGioIds\":[%d],\"kenhDat\":\"QUAY\"}".formatted(hoSo, khung))
                .andExpect(status().isBadRequest());
        postJson("/api/lich-kham/dat-kham", bn, "{\"hoSoId\":%d,\"khungGioIds\":[%d],\"kenhDat\":\"CHATBOT\"}".formatted(hoSo, khung))
                .andExpect(status().isOk()).andExpect(jsonPath("$.phieu[0].kenhDat").value("CHATBOT"));
    }

    @Test
    void thongTinCuaToiPhaiChonHoSoCuaChinhMinh() throws Exception {
        String bn = dangKy();
        String khac = dangKy();
        int hoSoKhac = taoHoSo(khac, "Người Khác");
        int id = moHoiThoai(bn);

        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Cho tôi xem đơn thuốc\"}")
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("chưa có hồ sơ")));

        int hoSo1 = taoHoSo(bn, "Hồ Sơ Một");
        taoHoSo(bn, "Hồ Sơ Hai");
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Cho tôi xem đơn thuốc\"}")
                .andExpect(jsonPath("$.traLoi.the[0].loai").value("CHON_HO_SO"))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.muc").value("DON_THUOC"));

        putJson(URL + "/" + id + "/ho-so", bn, "{\"hoSoId\":" + hoSoKhac + "}").andExpect(status().isNotFound());
        putJson(URL + "/" + id + "/ho-so", khac, "{\"hoSoId\":" + hoSoKhac + "}").andExpect(status().isNotFound());
        putJson(URL + "/" + id + "/ho-so", bn, "{\"hoSoId\":" + hoSo1 + "}").andExpect(status().isNoContent());

        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Cho tôi xem đơn thuốc\"}")
                .andExpect(jsonPath("$.traLoi.the[0].loai").value("THONG_TIN"))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.hoSoId").value(hoSo1));
        postJson(URL, bn, null).andExpect(jsonPath("$.hoSoId").value(hoSo1));
        // Yêu cầu đọc dữ liệu được xử lý trực tiếp bằng luật + công cụ; không gửi tên hồ sơ cho mô hình.
        verify(moHinh, never()).goi(anyList(), anyList(), anyInt(), anyDouble(), any());
    }

    @Test
    void aiModelLoiThiCheDoLuat() throws Exception {
        String bn = dangKy();
        int hoSo = taoHoSo(bn, "Hồ Sơ Luật");
        int id = moHoiThoai(bn);
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any())).thenThrow(new LoiMoHinh("ai-model không phản hồi", null));
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Cho tôi xem đơn thuốc\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nguon").value("QUY_TAC"))
                .andExpect(jsonPath("$.traLoi.the[0].loai").value("THONG_TIN"))
                .andExpect(jsonPath("$.traLoi.the[0].duLieu.hoSoId").value(hoSo));
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Kể chuyện cười đi\"}")
                .andExpect(jsonPath("$.nguon").value("CHE_DO_LUAT"))
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("tạm bận")));
        verify(moHinh).goi(anyList(), anyList(), anyInt(), anyDouble(), any());
    }

    @Test
    void cauKeThuocCuaMoHinhBiThay() throws Exception {
        String bn = dangKy();
        int id = moHoiThoai(bn);
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any()))
                .thenReturn(new MoHinhChuanOpenAi.PhanHoi("Bạn uống paracetamol 500mg mỗi 6 giờ nhé.", List.of()));
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Tôi sốt thì uống gì?\"}")
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("không thể tư vấn về thuốc")))
                .andExpect(jsonPath("$.traLoi.noiDung").value(org.hamcrest.Matchers.not(containsString("paracetamol"))));
    }

    @Test
    void quyenSoHuuKiemHopLeVaDongHoiThoai() throws Exception {
        postJson(URL, null, null).andExpect(status().isUnauthorized());
        postJson(URL, admin(), null).andExpect(status().isForbidden());

        String bn1 = dangKy();
        String bn2 = dangKy();
        int id = moHoiThoai(bn1);
        postJson(URL + "/" + id + "/tin-nhan", bn2, "{\"noiDung\":\"xin chào\"}").andExpect(status().isNotFound());
        postJson(URL + "/" + id + "/dong", bn2, null).andExpect(status().isNotFound());
        postJson(URL + "/" + id + "/tin-nhan", bn1, "{\"noiDung\":\"  \"}").andExpect(status().isBadRequest());
        postJson(URL + "/" + id + "/tin-nhan", bn1, "{\"noiDung\":\"" + "a".repeat(1001) + "\"}").andExpect(status().isBadRequest());

        postJson(URL + "/" + id + "/dong", bn1, null).andExpect(status().isNoContent());
        postJson(URL + "/" + id + "/tin-nhan", bn1, "{\"noiDung\":\"xin chào\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("HOI_THOAI_DA_DONG"));
        assertThat(moHoiThoai(bn1)).isNotEqualTo(id);
    }
}
