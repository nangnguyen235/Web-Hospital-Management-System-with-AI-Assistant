package vn.nhom6.his;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.nhom6.his.shared.kernel.IEmailService;
import vn.nhom6.his.shared.kernel.IStorageService;

/**
 * Tải ảnh đại diện lên R2 (cloudflare-r2.md mục 2, 3; NFR-04): kiểm định dạng, kích thước, quyền, lưu object key,
 * trả Presigned URL, xóa ảnh cũ. R2 được giả lập — không gọi mạng. File kết quả xét nghiệm kiểm trong HanhTrinhKhamTests.
 */
@SpringBootTest(properties = {
        "his.jwt.key=khoa-test-chi-dung-trong-test-tich-hop-0123456789",
        "his.seed.admin.email=admin@thehos.test",
        "his.seed.admin.so-dien-thoai=0900000000",
        "his.seed.admin.mat-khau=MatKhauTest@123",
})
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class LuuTruTepTests {

    private static final AtomicInteger SO = new AtomicInteger(900);
    private static final String R2 = "https://r2.test/";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    IEmailService email;

    @MockitoBean
    IStorageService storage;

    @BeforeEach
    void r2GiaLap() {
        when(storage.presignedUrl(anyString())).thenAnswer(i -> R2 + i.getArgument(0));
    }

    // ---------- tiện ích ----------
    private ResultActions postJson(String url, String token, String body) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req);
    }

    private static String token(ResultActions r) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private String admin() throws Exception {
        return token(postJson("/api/nguoi-dung/dang-nhap", null,
                "{\"tenDangNhap\":\"admin@thehos.test\",\"matKhau\":\"MatKhauTest@123\"}").andExpect(status().isOk()));
    }

    private String otpCuoi(String den) {
        ArgumentCaptor<String> noiDung = ArgumentCaptor.forClass(String.class);
        verify(email, atLeastOnce()).gui(eq(den), anyString(), noiDung.capture());
        Matcher m = Pattern.compile(">(\\d{6})<").matcher(noiDung.getValue());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    /** Đăng ký một bệnh nhân mới, trả token. */
    private String dangKy() throws Exception {
        int n = SO.incrementAndGet();
        String mail = "anh" + n + "@thehos.test";
        String sdt = "094" + String.format("%07d", n);
        postJson("/api/nguoi-dung/dang-ky/gui-otp", null, "{\"email\":\"" + mail + "\",\"soDienThoai\":\"" + sdt + "\"}")
                .andExpect(status().isNoContent());
        return token(postJson("/api/nguoi-dung/dang-ky", null, """
                {"email":"%s","soDienThoai":"%s","hoTen":"Bệnh Nhân Ảnh","matKhau":"matkhau1","otp":"%s"}
                """.formatted(mail, sdt, otpCuoi(mail))).andExpect(status().isOk()));
    }

    private ResultActions guiAnh(String url, String token, String ten, String mime, int kichThuoc) throws Exception {
        var file = new MockMultipartFile("file", ten, mime, new byte[kichThuoc]);
        return mvc.perform(multipart(HttpMethod.PUT, url).file(file).header("Authorization", "Bearer " + token));
    }

    private static String noiDung(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    // ---------- ảnh đại diện tài khoản ----------
    @Test
    void anhDaiDienTaiKhoanKiemTraVaThayAnhCu() throws Exception {
        String bn = dangKy();
        String url = "/api/nguoi-dung/toi/anh-dai-dien";

        guiAnh(url, bn, "a.txt", "text/plain", 100)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("SAI_DINH_DANG"));
        guiAnh(url, bn, "a.gif", "image/gif", 100)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("SAI_DINH_DANG"));
        guiAnh(url, bn, "to.jpg", "image/jpeg", 2 * 1024 * 1024 + 1)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("QUA_KICH_THUOC"));
        verify(storage, never()).upload(any(), anyLong(), anyString(), anyString());

        String url1 = noiDung(guiAnh(url, bn, "a.jpg", "image/jpeg", 100 * 1024).andExpect(status().isOk()));
        assertThat(url1).startsWith(R2 + "tai-khoan/").endsWith(".jpg");
        String key1 = url1.substring(R2.length());
        verify(storage).upload(any(), eq(100L * 1024), eq(key1), eq("image/jpeg"));
        mvc.perform(get("/api/nguoi-dung/toi").header("Authorization", "Bearer " + bn))
                .andExpect(jsonPath("$.anhDaiDienUrl").value(url1));

        // Đổi ảnh lần hai: key mới, ảnh cũ bị xóa khỏi bucket
        String url2 = noiDung(guiAnh(url, bn, "b.png", "image/png", 2048).andExpect(status().isOk()));
        assertThat(url2).startsWith(R2 + "tai-khoan/").endsWith(".png").isNotEqualTo(url1);
        verify(storage).delete(key1);
        mvc.perform(get("/api/nguoi-dung/toi").header("Authorization", "Bearer " + bn))
                .andExpect(jsonPath("$.anhDaiDienUrl").value(url2));
    }

    @Test
    void chuaDangNhapKhongTaiDuocAnh() throws Exception {
        mvc.perform(multipart(HttpMethod.PUT, "/api/nguoi-dung/toi/anh-dai-dien")
                        .file(new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[10])))
                .andExpect(status().isUnauthorized());
    }

    // ---------- ảnh nhân viên (Admin, FR-AD-03) ----------
    @Test
    void anhNhanVienChiAdminDuocDoi() throws Exception {
        String ad = admin();
        int n = SO.incrementAndGet();
        int khoa = JsonPath.read(noiDung(postJson("/api/danh-muc/khoa", ad, "{\"tenKhoa\":\"Khoa Ảnh " + n + "\"}")
                .andExpect(status().isOk())), "$.id");
        int nv = JsonPath.read(noiDung(postJson("/api/nguoi-dung/admin/nhan-vien", ad, """
                {"hoTen":"BS Ảnh %d","email":"bsanh%d@thehos.test","soDienThoai":"093%07d","matKhau":"matkhau1",
                 "gioiTinh":"NAM","loaiNhanVien":"BAC_SI","hocHam":"BS","khoaId":%d}""".formatted(n, n, n, khoa))
                .andExpect(status().isOk())), "$.id");
        String url = "/api/nguoi-dung/admin/nhan-vien/" + nv + "/anh-dai-dien";

        guiAnh(url, dangKy(), "a.jpg", "image/jpeg", 1000).andExpect(status().isForbidden());
        guiAnh(url, ad, "a.pdf", "application/pdf", 1000)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.title").value("SAI_DINH_DANG"));

        guiAnh(url, ad, "a.webp", "image/webp", 1000).andExpect(status().isOk())
                .andExpect(content().string(startsWith(R2 + "nhan-vien/" + nv + "/")));
        mvc.perform(get("/api/nguoi-dung/admin/nhan-vien/" + nv).header("Authorization", "Bearer " + ad))
                .andExpect(jsonPath("$.anhDaiDienUrl").value(startsWith(R2 + "nhan-vien/" + nv + "/")));
        // Trang tìm bác sĩ công khai cũng nhận Presigned URL
        mvc.perform(get("/api/nguoi-dung/bac-si/" + nv))
                .andExpect(jsonPath("$.anhDaiDienUrl").value(startsWith(R2 + "nhan-vien/" + nv + "/")));
    }
}
