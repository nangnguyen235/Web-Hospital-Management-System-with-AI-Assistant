package vn.nhom6.his;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.nhom6.his.shared.kernel.IEmailService;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;
import vn.nhom6.his.trolyai.chung.services.TinNhanMoHinh;
import vn.nhom6.his.trolyai.chung.services.TroLyMoHinhService;

/**
 * AI 1 – Chatbot (FR-BN-17, BR-23) với MySQL thật, mô hình giả lập (không cần Ollama/Gemini): luật cấp cứu chạy trước mô hình,
 * khoa do backend chọn theo từ khóa, prompt che SĐT/CCCD, mô hình lỗi vẫn trả lời, quyền sở hữu hội thoại.
 */
@SpringBootTest(properties = {
        "his.jwt.key=khoa-test-chi-dung-trong-test-tich-hop-0123456789",
        "his.seed.admin.email=admin@thehos.test",
        "his.seed.admin.so-dien-thoai=0900000000",
        "his.seed.admin.mat-khau=MatKhauTest@123",
        "his.tro-ly-ai.khoa-mac-dinh=Khoa Mặc Định AI",
})
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class TroLyAiTests {

    private static final AtomicInteger SO = new AtomicInteger(700);
    private static final String URL = "/api/tro-ly-ai/hoi-thoai";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    IEmailService email;

    @MockitoBean
    TroLyMoHinhService moHinh;

    // ---------- tiện ích ----------
    private ResultActions postJson(String url, String token, String body) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(body == null ? "{}" : body);
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req);
    }

    private static String noiDung(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    private String admin() throws Exception {
        return JsonPath.read(noiDung(postJson("/api/nguoi-dung/dang-nhap", null,
                "{\"tenDangNhap\":\"admin@thehos.test\",\"matKhau\":\"MatKhauTest@123\"}").andExpect(status().isOk())), "$.accessToken");
    }

    private String dangKy() throws Exception {
        int n = SO.incrementAndGet();
        String mail = "chat" + n + "@thehos.test";
        String sdt = "095" + String.format("%07d", n);
        postJson("/api/nguoi-dung/dang-ky/gui-otp", null, "{\"email\":\"" + mail + "\",\"soDienThoai\":\"" + sdt + "\"}")
                .andExpect(status().isNoContent());
        ArgumentCaptor<String> thu = ArgumentCaptor.forClass(String.class);
        verify(email, atLeastOnce()).gui(eq(mail), anyString(), thu.capture());
        Matcher m = Pattern.compile(">(\\d{6})<").matcher(thu.getValue());
        assertThat(m.find()).isTrue();
        return JsonPath.read(noiDung(postJson("/api/nguoi-dung/dang-ky", null, """
                {"email":"%s","soDienThoai":"%s","hoTen":"Bệnh Nhân Chat","matKhau":"matkhau1","otp":"%s"}
                """.formatted(mail, sdt, m.group(1))).andExpect(status().isOk())), "$.accessToken");
    }

    private void taoKhoa(String ten, String tuKhoa) throws Exception {
        postJson("/api/danh-muc/khoa", admin(), "{\"tenKhoa\":\"%s\",\"tuKhoaTrieuChung\":\"%s\"}".formatted(ten, tuKhoa))
                .andExpect(status().isOk());
    }

    private int moHoiThoai(String token) throws Exception {
        return JsonPath.read(noiDung(postJson(URL, token, null).andExpect(status().isOk())), "$.id");
    }

    @SuppressWarnings("unchecked")
    private List<TinNhanMoHinh> promptCuoi() {
        ArgumentCaptor<List<TinNhanMoHinh>> c = ArgumentCaptor.forClass(List.class);
        verify(moHinh, atLeastOnce()).hoi(c.capture());
        return c.getValue();
    }

    // ---------- kiểm thử ----------
    @Test
    void goiYKhoaTheoTuKhoaVaGuiPromptDaCheThongTin() throws Exception {
        String khoa = "Tai Mũi Họng AI " + SO.incrementAndGet();
        taoKhoa(khoa, "ngứa tai kỳ lạ, ù tai kéo dài");
        String bn = dangKy();
        int id = moHoiThoai(bn);
        when(moHinh.hoi(any())).thenReturn(Optional.of(
                new TroLyMoHinhService.KetQua("Bạn nên khám khoa Tai Mũi Họng.", NguonTraLoi.MO_HINH_NOI_BO)));

        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Tôi bị ngứa tai kỳ lạ, SĐT 0912 345 678\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cauHoi.soThuTu").value(1))
                .andExpect(jsonPath("$.traLoi.soThuTu").value(2))
                .andExpect(jsonPath("$.traLoi.laTroLy").value(true))
                .andExpect(jsonPath("$.traLoi.noiDung").value("Bạn nên khám khoa Tai Mũi Họng."))
                .andExpect(jsonPath("$.goiY.tenKhoa").value(khoa))
                .andExpect(jsonPath("$.capCuu").value(false))
                .andExpect(jsonPath("$.nguon").value("MO_HINH_NOI_BO"));
        List<TinNhanMoHinh> p = promptCuoi();
        assertThat(p.getFirst().role()).isEqualTo("system");
        assertThat(p.getFirst().content()).contains("\nKhoa gợi ý: " + khoa + "\n").containsPattern("Danh sách khoa: .*" + khoa);
        assertThat(p.getLast().content()).isEqualTo("Tôi bị ngứa tai kỳ lạ, SĐT [đã ẩn]");

        // Hỏi tiếp không nêu triệu chứng: vẫn gợi ý khoa của câu trước, prompt có lịch sử
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Vậy đặt lịch thế nào?\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cauHoi.soThuTu").value(3))
                .andExpect(jsonPath("$.goiY.tenKhoa").value(khoa));
        assertThat(promptCuoi()).extracting(TinNhanMoHinh::role).containsExactly("system", "user", "assistant", "user");

        // Mở lại → cùng hội thoại, đủ 4 tin
        postJson(URL, bn, null).andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.tinNhan.length()").value(4));
    }

    @Test
    void trieuChungChungThiGoiYKhoaMacDinh() throws Exception {
        taoKhoa("Khoa Mặc Định AI", "");
        String bn = dangKy();
        int id = moHoiThoai(bn);
        when(moHinh.hoi(any())).thenReturn(Optional.of(new TroLyMoHinhService.KetQua("Bạn khám tổng quát trước nhé.",
                NguonTraLoi.MO_HINH_NOI_BO)));
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Tôi thấy trong người không khỏe\"}")
                .andExpect(jsonPath("$.goiY.tenKhoa").value("Khoa Mặc Định AI"));
        // Câu hỏi hướng dẫn không có triệu chứng → không gợi ý khoa
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Thanh toán bằng cách nào?\"}")
                .andExpect(jsonPath("$.goiY").doesNotExist());
        assertThat(promptCuoi().getFirst().content()).contains("Khoa gợi ý: Chưa xác định");
    }

    @Test
    void capCuuTraLoiNgayKhongGoiMoHinh() throws Exception {
        String bn = dangKy();
        int id = moHoiThoai(bn);
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Bố tôi đột nhiên khó thở, môi tím tái\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capCuu").value(true))
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("115")))
                .andExpect(jsonPath("$.goiY").doesNotExist())
                .andExpect(jsonPath("$.nguon").value("QUY_TAC"));
        verify(moHinh, never()).hoi(any());
    }

    @Test
    void moHinhLoiVanTraLoiKemKhoaGoiY() throws Exception {
        String khoa = "Da liễu AI " + SO.incrementAndGet();
        taoKhoa(khoa, "nổi mẩn đỏ lạ");
        String bn = dangKy();
        int id = moHoiThoai(bn);
        when(moHinh.hoi(any())).thenReturn(Optional.empty());
        postJson(URL + "/" + id + "/tin-nhan", bn, "{\"noiDung\":\"Tôi bị nổi mẩn đỏ lạ ở tay\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nguon").value("QUY_TAC"))
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString("tạm bận")))
                .andExpect(jsonPath("$.traLoi.noiDung").value(containsString(khoa)))
                .andExpect(jsonPath("$.goiY.tenKhoa").value(khoa));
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
