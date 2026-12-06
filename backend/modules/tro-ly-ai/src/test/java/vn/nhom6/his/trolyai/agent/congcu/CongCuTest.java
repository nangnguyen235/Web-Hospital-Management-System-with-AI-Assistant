package vn.nhom6.his.trolyai.agent.congcu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.nhom6.his.contracts.hosobenhan.HoSoBenhAnContracts;
import vn.nhom6.his.contracts.hosobenhan.HoSoBenhAnContracts.TheoDoiSucKhoe;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts.LichConCho;
import vn.nhom6.his.contracts.lichkham.LichKhamContracts.LichInfo;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts.HoSoInfo;
import vn.nhom6.his.trolyai.agent.hangrao.LuatTroLyTest;
import vn.nhom6.his.trolyai.agent.services.GoiYKhoaService;
import vn.nhom6.his.trolyai.agent.services.NguCanhPhien;
import vn.nhom6.his.trolyai.chung.services.GoiCongCu;
import vn.nhom6.his.trolyai.rag.constant.PhamVi;
import vn.nhom6.his.trolyai.rag.services.KienThucClient;

/** 6 công cụ + danh sách trắng (BR-23): danh tính từ ngữ cảnh, kiểm tham số, thẻ lấy từ dữ liệu thật. */
class CongCuTest {

    private static final LocalDate HOM_NAY = LocalDate.of(2026, 11, 20);
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final NguoiDungContracts nguoiDung = mock(NguoiDungContracts.class);
    private final LichKhamContracts lichKham = mock(LichKhamContracts.class);
    private final HoSoBenhAnContracts hoSoBenhAn = mock(HoSoBenhAnContracts.class);
    private final KienThucClient kienThuc = mock(KienThucClient.class);
    private final GoiYKhoaService goiYKhoa = mock(GoiYKhoaService.class);
    private final ChonHoSo chonHoSo = new ChonHoSo(nguoiDung);
    private final Clock clock = Clock.fixed(HOM_NAY.atTime(9, 0).atZone(VN).toInstant(), VN);

    private final BoCongCu bo = new BoCongCu(List.of(new TraCuuKienThucCongCu(kienThuc), new GoiYKhoaCongCu(goiYKhoa),
            new TimBacSiCongCu(nguoiDung), new TimLichKhamCongCu(lichKham, nguoiDung), new ThongTinCuaToiCongCu(chonHoSo),
            new TheoDoiSucKhoeCongCu(chonHoSo, hoSoBenhAn, lichKham, clock)));

    private static NguCanhCongCu nc(NguCanhPhien phien) {
        return new NguCanhCongCu(7, List.of(PhamVi.CONG_KHAI), HOM_NAY, LuatTroLyTest.KHOA, "câu hỏi", null, phien,
                Instant.now().plusSeconds(45));
    }

    private static HoSoInfo hoSo(long id) {
        return new HoSoInfo(id, 7L, null, "Nguyễn Văn A", LocalDate.of(1990, 1, 1), "NAM", null, null, null, false);
    }

    @Test
    void danhSachTrangKhopCongCuJson() {
        assertThat(bo.dinhNghia()).hasSize(6);
        assertThatThrownBy(() -> new BoCongCu(List.of(new TimBacSiCongCu(nguoiDung)))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tenLaHoacThamSoSaiTraLoiChoMoHinhKhongChay() {
        assertThat(bo.chay(new GoiCongCu("c", "xoa_benh_an", "{}"), nc(NguCanhPhien.TRONG)).ketQua().choMoHinh())
                .contains("không có công cụ");
        var tt = bo.chay(new GoiCongCu("c", "tim_lich_kham", "{\"khoa_id\": 999}"), nc(NguCanhPhien.TRONG));
        assertThat(tt.ketQua().choMoHinh()).startsWith("Lỗi tham số");
        assertThat(tt.nhatKy().trangThai()).isEqualTo("LOI_THAM_SO");
        assertThat(bo.chay(new GoiCongCu("c", "tim_lich_kham", "khong-phai-json"), nc(NguCanhPhien.TRONG)).ketQua().choMoHinh())
                .startsWith("Lỗi tham số");
        verifyNoInteractions(lichKham);
    }

    @Test
    void timLichKhamGioiHan14NgayVaTheLayTuCsdl() {
        when(lichKham.lichConCho(eq(9), eq(null), any(), any(), eq("SANG"), anyInt())).thenReturn(List.of(
                new LichConCho(55, 3, "BS. Hùng", 9, HOM_NAY.plusDays(1), "SANG", new BigDecimal("150000.00"), 4)));
        NguCanhCongCu c = nc(NguCanhPhien.TRONG);
        var kq = bo.chay(new GoiCongCu("c", "tim_lich_kham",
                "{\"khoa_id\": \"9\", \"tu_ngay\": \"2026-11-01\", \"den_ngay\": \"2026-12-31\", \"buoi\": \"sang\"}"), c).ketQua();
        verify(lichKham).lichConCho(9, null, HOM_NAY, HOM_NAY.plusDays(14), "SANG", 6);
        assertThat(kq.coCauMau()).isTrue();
        assertThat(kq.the()).singleElement().satisfies(t -> {
            assertThat(t.loai()).isEqualTo("LICH_KHAM");
            assertThat((List<?>) t.duLieu().get("lich")).singleElement().satisfies(l -> assertThat(((Map<?, ?>) l).get("lichKhamId")).isEqualTo(55L));
        });
        assertThat(c.phien().khoaId()).isEqualTo(9);
    }

    @Test
    void timLichKhamLayKhoaVaNgayBenhNhanNoiRoThayThamSoMoHinh() {
        when(lichKham.lichConCho(any(), any(), any(), any(), any(), anyInt())).thenReturn(List.of());
        // Lỗi thật của mô hình (đánh giá lần 3): đọc nhầm id khoa, tính "tuần sau" lệch 3 ngày. HOM_NAY = Thứ 6 20/11/2026.
        NguCanhCongCu c = new NguCanhCongCu(7, List.of(PhamVi.CONG_KHAI), HOM_NAY, LuatTroLyTest.KHOA,
                "Tìm giúp mình lịch khám bên Thần kinh tuần sau", null, NguCanhPhien.TRONG, Instant.now().plusSeconds(45));
        bo.chay(new GoiCongCu("c", "tim_lich_kham",
                "{\"khoa_id\": 3, \"tu_ngay\": \"2026-11-26\", \"den_ngay\": \"2026-12-02\"}"), c);
        verify(lichKham).lichConCho(10, null, LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29), null, 6);
        assertThat(c.phien().khoaId()).isEqualTo(10);
    }

    @Test
    void timLichKhamDungKhoaTrongMemoryKhiKhongNoiKhoa() {
        when(lichKham.lichConCho(any(), any(), any(), any(), any(), anyInt())).thenReturn(List.of());
        var kq = bo.chay(new GoiCongCu("c", "tim_lich_kham", "{}"), nc(new NguCanhPhien(null, 5, null))).ketQua();
        verify(lichKham).lichConCho(5, null, HOM_NAY, HOM_NAY.plusDays(7), null, 6);
        assertThat(kq.cauMau()).startsWith("Hiện chưa có lịch còn chỗ");
    }

    @Test
    void thongTinCuaToiChiDungHoSoCuaTaiKhoan() {
        when(nguoiDung.hoSoCuaTaiKhoan(7)).thenReturn(List.of(hoSo(11), hoSo(12)));
        // Memory trỏ hồ sơ của người khác (99) → không dùng, hỏi chọn hồ sơ
        var hoi = bo.chay(new GoiCongCu("c", "xem_thong_tin_cua_toi", "{\"muc\": \"DON_THUOC\"}"), nc(new NguCanhPhien(99L, null, null)));
        assertThat(hoi.ketQua().the()).singleElement().satisfies(t -> {
            assertThat(t.loai()).isEqualTo("CHON_HO_SO");
            assertThat(t.duLieu()).doesNotContainKey("hoTen");
        });
        var co = bo.chay(new GoiCongCu("c", "xem_thong_tin_cua_toi", "{\"muc\": \"DON_THUOC\"}"), nc(new NguCanhPhien(12L, null, null)));
        assertThat(co.ketQua().the()).singleElement().satisfies(t -> assertThat(t.duLieu()).containsEntry("hoSoId", 12L));
        assertThat(co.ketQua().choMoHinh()).doesNotContain("Nguyễn");
    }

    @Test
    void theoDoiSucKhoeTuDuLieuCoSan() {
        when(nguoiDung.hoSoCuaTaiKhoan(7)).thenReturn(List.of(hoSo(11)));
        LocalDateTime den = LocalDateTime.now(clock);
        when(hoSoBenhAn.theoDoiSucKhoe(7, 11, den.minusDays(7), den))
                .thenReturn(new TheoDoiSucKhoe(6, 2, 2, 40L, HOM_NAY.minusDays(10), HOM_NAY.plusDays(5), 40L));
        when(lichKham.layLich(40)).thenReturn(Optional.of(new LichInfo(40, 3, 1, 1, 9, HOM_NAY.minusDays(10), "SANG", 0)));
        var kq = bo.chay(new GoiCongCu("c", "theo_doi_suc_khoe", "{}"), nc(NguCanhPhien.TRONG)).ketQua();
        assertThat(kq.cauMau()).contains("6/10 lần nhắc (60%)").contains("cố gắng uống thuốc")
                .contains("hẹn tái khám ngày 25/11/2026");
        assertThat(kq.the()).singleElement().satisfies(t -> {
            assertThat(t.loai()).isEqualTo("THEO_DOI");
            assertThat(t.duLieu()).containsEntry("bacSiId", 3L).containsEntry("khoaId", 9).containsEntry("quaHanTaiKham", false);
        });
    }

    @Test
    void goiYKhoaTheoLuatKhongTheoMoHinh() {
        when(goiYKhoa.goiY(any(), any(), any())).thenReturn(Optional.empty());
        var kq = bo.chay(new GoiCongCu("c", "goi_y_khoa", "{\"trieu_chung\": \"mệt\"}"), nc(NguCanhPhien.TRONG)).ketQua();
        assertThat(kq.choMoHinh()).startsWith("Khoa gợi ý: Chưa xác định");
        assertThat(kq.the()).isEmpty();
    }

    @Test
    void traCuuChiTrongPhamViCuaNguCanh() {
        when(kienThuc.tim(eq("giờ khám"), eq(List.of(PhamVi.CONG_KHAI)), eq(3), any())).thenReturn(List.of(
                new KienThucClient.DoanKienThuc("huong-dan-thehos", "Giờ khám", "Sáng 7:00 đến 11:00", "CONG_KHAI")));
        var kq = bo.chay(new GoiCongCu("c", "tra_cuu_kien_thuc", "{\"cau_hoi\": \"giờ khám\"}"), nc(NguCanhPhien.TRONG)).ketQua();
        assertThat(kq.laTuVan()).isTrue();
        assertThat(kq.choMoHinh()).contains("[Giờ khám] Sáng 7:00");
        assertThat(kq.the()).singleElement().satisfies(t -> assertThat(t.loai()).isEqualTo("NGUON"));
    }
}
