package vn.nhom6.his;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.nhom6.his.shared.kernel.IEmailService;
import vn.nhom6.his.shared.kernel.IStorageService;

/**
 * Lớp cha của mọi test tích hợp (MySQL thật qua Testcontainers, MockMvc). Gom cấu hình và hàm tiện ích dùng chung.
 * <ul>
 *   <li>Email (OTP) và Cloudflare R2 giả lập: không gọi mạng; Presigned URL có dạng {@code https://r2.test/{key}}.</li>
 *   <li>Thuộc tính riêng của lớp con khai bằng {@code @TestPropertySource}. Lớp con có cùng cấu hình thì Spring dùng
 *       chung một context (một CSDL), nên mỗi lớp tạo dữ liệu với email, SĐT, tên khoa có tiền tố riêng.</li>
 * </ul>
 */
@SpringBootTest(properties = {
        "his.jwt.key=khoa-test-chi-dung-trong-test-tich-hop-0123456789",
        "his.seed.admin.email=" + TichHopCoSo.ADMIN_EMAIL,
        "his.seed.admin.so-dien-thoai=0900000000",
        "his.seed.admin.mat-khau=" + TichHopCoSo.ADMIN_MAT_KHAU,
})
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
abstract class TichHopCoSo {

    static final String ADMIN_EMAIL = "admin@thehos.test";
    static final String ADMIN_MAT_KHAU = "MatKhauTest@123";
    static final String R2 = "https://r2.test/";

    @Autowired
    protected MockMvc mvc;

    @MockitoBean
    protected IEmailService email;

    @MockitoBean
    protected IStorageService storage;

    @BeforeEach
    void r2GiaLap() {
        when(storage.presignedUrl(anyString())).thenAnswer(i -> R2 + i.getArgument(0));
    }

    // ---------- gọi API ----------
    protected ResultActions postJson(String url, String token, String body) throws Exception {
        return goi(post(url).contentType(MediaType.APPLICATION_JSON).content(body == null ? "" : body), token);
    }

    protected ResultActions putJson(String url, String token, String body) throws Exception {
        return goi(put(url).contentType(MediaType.APPLICATION_JSON).content(body == null ? "" : body), token);
    }

    protected ResultActions getJson(String url, String token) throws Exception {
        return goi(get(url), token);
    }

    private ResultActions goi(MockHttpServletRequestBuilder req, String token) throws Exception {
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req);
    }

    protected static String noiDung(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    protected static <T> T doc(ResultActions r, String path) throws Exception {
        return JsonPath.read(noiDung(r), path);
    }

    // ---------- tài khoản ----------
    protected String dangNhap(String tenDangNhap, String matKhau) throws Exception {
        return doc(postJson("/api/nguoi-dung/dang-nhap", null,
                "{\"tenDangNhap\":\"" + tenDangNhap + "\",\"matKhau\":\"" + matKhau + "\"}").andExpect(status().isOk()),
                "$.accessToken");
    }

    /** Đăng nhập Admin gốc (seed): vai trò QUAN_TRI, có hạn token. */
    protected String admin() throws Exception {
        return doc(postJson("/api/nguoi-dung/dang-nhap", null,
                "{\"tenDangNhap\":\"" + ADMIN_EMAIL + "\",\"matKhau\":\"" + ADMIN_MAT_KHAU + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("QUAN_TRI"))
                .andExpect(jsonPath("$.hetHan").isString()), "$.accessToken");
    }

    /** OTP 6 số trong email cuối cùng gửi tới {@code den}. */
    protected String otpCuoi(String den) {
        ArgumentCaptor<String> thu = ArgumentCaptor.forClass(String.class);
        verify(email, atLeastOnce()).gui(eq(den), anyString(), thu.capture());
        Matcher m = Pattern.compile(">(\\d{6})<").matcher(thu.getValue());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    /** Đăng ký bệnh nhân mới (xin OTP → đăng ký), mật khẩu {@code matkhau1}; trả token. */
    protected String dangKy(String mail, String soDienThoai, String hoTen) throws Exception {
        postJson("/api/nguoi-dung/dang-ky/gui-otp", null,
                "{\"email\":\"" + mail + "\",\"soDienThoai\":\"" + soDienThoai + "\"}").andExpect(status().isNoContent());
        return doc(postJson("/api/nguoi-dung/dang-ky", null, """
                {"email":"%s","soDienThoai":"%s","hoTen":"%s","matKhau":"matkhau1","otp":"%s"}
                """.formatted(mail, soDienThoai, hoTen, otpCuoi(mail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("BENH_NHAN")), "$.accessToken");
    }
}
