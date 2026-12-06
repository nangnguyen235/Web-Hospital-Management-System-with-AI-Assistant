package vn.nhom6.his.trolyai.agent.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import vn.nhom6.his.trolyai.agent.dto.GoiYChat;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.shared.kernel.CurrentUser;
import vn.nhom6.his.shared.kernel.LoiNghiepVuException;
import vn.nhom6.his.shared.kernel.VaiTro;
import vn.nhom6.his.trolyai.agent.congcu.BoCongCu;
import vn.nhom6.his.trolyai.agent.congcu.KetQuaCongCu;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.hangrao.CheDoLuat;
import vn.nhom6.his.trolyai.agent.hangrao.HangRaoVao;
import vn.nhom6.his.trolyai.agent.hangrao.LuatTroLyTest;
import vn.nhom6.his.trolyai.agent.services.HoiThoaiService.NhatKyCongCu;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;
import vn.nhom6.his.trolyai.chung.services.GoiCongCu;
import vn.nhom6.his.trolyai.chung.services.LoiMoHinh;
import vn.nhom6.his.trolyai.chung.services.MoHinhChuanOpenAi;
import vn.nhom6.his.trolyai.chung.services.TinNhanMoHinh;

/** Vòng agent của BR-23 với mô hình, công cụ giả — không cần Spring, không cần ai-model. */
class AgentServiceTest {

    private static final TroLyAiProperties CAU_HINH = new TroLyAiProperties("http://ai-model:8000", 45, 2, 3, "Nội tổng quát", 6, 256, 0.3);
    private static final LocalDateTime BAY_GIO = LocalDateTime.of(2026, 11, 20, 9, 0);

    private final CurrentUser currentUser = mock(CurrentUser.class);
    private final HoiThoaiService hoiThoai = mock(HoiThoaiService.class);
    private final GoiYKhoaService goiYKhoa = mock(GoiYKhoaService.class);
    private final MoHinhChuanOpenAi moHinh = mock(MoHinhChuanOpenAi.class);
    private final BoCongCu boCongCu = mock(BoCongCu.class);
    private final CheDoLuat cheDoLuat = mock(CheDoLuat.class);
    private final NguoiDungContracts nguoiDung = mock(NguoiDungContracts.class);
    private AgentService agent;

    @BeforeEach
    void chuanBi() {
        Clock clock = Clock.fixed(BAY_GIO.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(), ZoneId.of("Asia/Ho_Chi_Minh"));
        agent = new AgentService(currentUser, hoiThoai, goiYKhoa, moHinh, boCongCu, cheDoLuat, new HangRaoVao(CAU_HINH),
                nguoiDung, CAU_HINH, clock);
        when(currentUser.taiKhoanId()).thenReturn(7L);
        when(currentUser.vaiTro()).thenReturn(VaiTro.BENH_NHAN);
        when(goiYKhoa.danhSachKhoa()).thenReturn(LuatTroLyTest.KHOA);
        when(boCongCu.dinhNghia()).thenReturn(List.of());
        when(hoiThoai.luuCauHoi(anyLong(), anyLong(), anyString(), anyInt(), any())).thenAnswer(inv -> new HoiThoaiService.CauHoiDaLuu(
                new TroLyDto.TinNhan(1, 1, false, inv.getArgument(2), BAY_GIO, List.of()), List.of(), NguCanhPhien.TRONG));
        when(hoiThoai.luuTraLoi(anyLong(), anyString(), anyList(), anyList(), any())).thenAnswer(inv ->
                new TroLyDto.TinNhan(2, 2, true, inv.getArgument(1), BAY_GIO, inv.getArgument(2)));
    }

    private static MoHinhChuanOpenAi.PhanHoi goi(String ten, String thamSo) {
        return new MoHinhChuanOpenAi.PhanHoi("", List.of(new GoiCongCu("c1", ten, thamSo)));
    }

    private static MoHinhChuanOpenAi.PhanHoi noi(String cau) {
        return new MoHinhChuanOpenAi.PhanHoi(cau, List.of());
    }

    private static BoCongCu.ThucThi thucThi(KetQuaCongCu kq) {
        return new BoCongCu.ThucThi(kq, new NhatKyCongCu("x", "OK", 3));
    }

    @Test
    void hoiNgayGioDungMocNuaDemVietNamKhongGoiMoHinh() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-31T17:04:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        agent = new AgentService(currentUser, hoiThoai, goiYKhoa, moHinh, boCongCu, cheDoLuat, new HangRaoVao(CAU_HINH),
                nguoiDung, CAU_HINH, clock);
        var gio = agent.gui(1, "Bây giờ là mấy giờ vậy?", null);
        assertThat(gio.traLoi().noiDung()).contains("00:04", "giờ Việt Nam");
        assertThat(gio.nguon()).isEqualTo("QUY_TAC");
        assertThat(agent.gui(1, "hom nay la ngay may?", null).traLoi().noiDung()).contains("Thứ Sáu", "01/01/2027");
        assertThat(agent.gui(1, "Hôm qua là ngày bao nhiêu?", null).traLoi().noiDung()).contains("Thứ Năm", "31/12/2026");
        assertThat(agent.gui(1, "Ngày mai là thứ mấy?", null).traLoi().noiDung()).contains("Thứ Bảy", "02/01/2027");
        verifyNoInteractions(moHinh, boCongCu, goiYKhoa);
    }

    @Test
    void tatChatTuDoVanChoBamNutNhungKhongGoiMoHinh() {
        ReflectionTestUtils.setField(agent, "choChatTuDo", false);
        assertThatThrownBy(() -> agent.gui(1, "Xin chào", null))
                .isInstanceOf(LoiNghiepVuException.class);
        assertThatThrownBy(() -> agent.gui(1, "Hỏi tự do", null, GoiYChat.TIM_LICH))
                .isInstanceOf(LoiNghiepVuException.class);
        verifyNoInteractions(hoiThoai);
        var luat = new CheDoLuat(boCongCu, goiYKhoa);
        when(cheDoLuat.traLoiNut(eq(GoiYChat.HUY_LICH), any(), eq(false)))
                .thenAnswer(inv -> luat.traLoiNut(GoiYChat.HUY_LICH, inv.getArgument(1), false));
        var tl = agent.gui(1, "Hủy lịch", null, GoiYChat.HUY_LICH);
        assertThat(tl.traLoi().noiDung()).contains("15 phút");
        assertThat(tl.nguon()).isEqualTo("QUY_TAC");
        verifyNoInteractions(moHinh);
    }

    @Test
    void capCuuTraCauCoDinhKhongGoiMoHinh() {
        TroLyDto.TraLoi tl = agent.gui(1, "Bố tôi tự nhiên khó thở, môi tím tái", null);
        assertThat(tl.capCuu()).isTrue();
        assertThat(tl.nguon()).isEqualTo("QUY_TAC");
        assertThat(tl.traLoi().noiDung()).contains("115");
        verifyNoInteractions(moHinh, boCongCu);
    }

    @Test
    void congCuCoCauMauThiDungNgayKhongGoiMoHinhLanHai() {
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any())).thenReturn(goi("tim_lich_kham", "{\"khoa_id\": 9}"));
        var the = new TroLyDto.The("LICH_KHAM", Map.of("lich", List.of()));
        when(boCongCu.chay(any(GoiCongCu.class), any())).thenReturn(thucThi(KetQuaCongCu.ketThuc("tóm tắt", the, "Đây là các lịch còn chỗ.")));

        TroLyDto.TraLoi tl = agent.gui(1, "Tuần này khoa Tim mạch còn lịch không?", null);

        assertThat(tl.traLoi().noiDung()).isEqualTo("Đây là các lịch còn chỗ.");
        assertThat(tl.traLoi().the()).containsExactly(the);
        assertThat(tl.nguon()).isEqualTo("MO_HINH_NOI_BO");
        verify(moHinh, times(1)).goi(anyList(), anyList(), anyInt(), anyDouble(), any());
    }

    @Test
    void cauNghiepVuRoYRoiThangVaoCongCuVaGiuBuoiKham() {
        CheDoLuat luat = new CheDoLuat(boCongCu, goiYKhoa);
        var khoa = LuatTroLyTest.KHOA.getFirst();
        when(boCongCu.chay(eq("tim_lich_kham"), eq(Map.of("khoa_id", khoa.id(), "buoi", "SANG")), any()))
                .thenReturn(thucThi(KetQuaCongCu.ketThuc("lịch", null, "Có lịch còn chỗ.")));
        when(boCongCu.chay(eq("xem_thong_tin_cua_toi"), eq(Map.of("muc", "DON_THUOC")), any()))
                .thenReturn(thucThi(KetQuaCongCu.ketThuc("đơn", null, "Đây là đơn thuốc.")));
        when(cheDoLuat.traLoiTrucTiep(any())).thenAnswer(inv -> luat.traLoiTrucTiep(inv.getArgument(0)));

        assertThat(agent.gui(1, "Khoa " + khoa.tenKhoa() + " tuần sau còn lịch sáng không?", null).traLoi().noiDung())
                .isEqualTo("Có lịch còn chỗ.");
        assertThat(agent.gui(1, "Cho tôi xem đơn thuốc", null).nguon()).isEqualTo("QUY_TAC");
        verifyNoInteractions(moHinh);
    }

    @Test
    void timLichHoiLaiKhoaRoiNhanCauTraLoiNgan() {
        var luat = new CheDoLuat(boCongCu, goiYKhoa);
        when(cheDoLuat.traLoiTrucTiep(any())).thenAnswer(inv -> luat.traLoiTrucTiep(inv.getArgument(0)));
        assertThat(agent.gui(1, "Xin chào!", null).nguon()).isEqualTo("QUY_TAC");
        var hoi = agent.gui(1, "Tìm lịch khám", null);
        assertThat(hoi.traLoi().the().getFirst().loai()).isEqualTo("CHON_KHOA_LICH");
        var khoa = LuatTroLyTest.KHOA.getFirst();
        when(hoiThoai.luuCauHoi(anyLong(), anyLong(), anyString(), anyInt(), any())).thenReturn(
                new HoiThoaiService.CauHoiDaLuu(hoi.cauHoi(), List.of(hoi.cauHoi(), hoi.traLoi()), NguCanhPhien.TRONG));
        when(boCongCu.chay(eq("tim_lich_kham"), eq(Map.of("khoa_id", khoa.id())), any()))
                .thenReturn(thucThi(KetQuaCongCu.ketThuc("lịch", null, "Đã tra lịch.")));
        assertThat(agent.gui(1, khoa.tenKhoa(), null).traLoi().noiDung()).isEqualTo("Đã tra lịch.");
        assertThat(agent.gui(1, "Tìm lịch khám, bố tôi khó thở, môi tím tái", null).capCuu()).isTrue();
        verifyNoInteractions(moHinh);
    }

    @Test
    void cauNhacDonThuocNhungHoiCachDungVanQuaMoHinh() {
        var luat = new CheDoLuat(boCongCu, goiYKhoa);
        when(cheDoLuat.traLoiTrucTiep(any())).thenAnswer(inv -> luat.traLoiTrucTiep(inv.getArgument(0)));
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any()))
                .thenReturn(noi("Bạn nên hỏi bác sĩ đã kê đơn."));
        assertThat(agent.gui(1, "Đơn thuốc của tôi có thể đổi liều không?", null).nguon()).isEqualTo("MO_HINH_NOI_BO");
        verify(boCongCu, never()).chay(anyString(), any(), any());
    }

    @Test
    void cauMoHinhVietQuaGuardrailDauRa() {
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any()))
                .thenReturn(goi("tra_cuu_kien_thuc", "{\"cau_hoi\": \"sốt nên ăn gì\"}"))
                .thenReturn(noi("Bạn nên uống paracetamol 500mg và ăn cháo."));
        when(boCongCu.chay(any(GoiCongCu.class), any()))
                .thenReturn(thucThi(new KetQuaCongCu("[Sốt] uống đủ nước", List.of(), null, true)));

        TroLyDto.TraLoi tl = agent.gui(1, "Bị sốt nên ăn gì?", null);

        assertThat(tl.traLoi().noiDung()).startsWith("Xin lỗi, tôi không thể tư vấn về thuốc").doesNotContain("paracetamol");
        verify(moHinh, times(2)).goi(anyList(), anyList(), anyInt(), anyDouble(), any());
    }

    @Test
    void cauTuVanAnToanThemDongThamKhao() {
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any()))
                .thenReturn(goi("tra_cuu_kien_thuc", "{}")).thenReturn(noi("Khi sốt bạn nên uống đủ nước và nghỉ ngơi."));
        when(boCongCu.chay(any(GoiCongCu.class), any()))
                .thenReturn(thucThi(new KetQuaCongCu("[Sốt] uống đủ nước", List.of(), null, true)));
        assertThat(agent.gui(1, "Bị sốt nên ăn gì?", null).traLoi().noiDung()).endsWith("không thay cho việc khám bác sĩ.)");
    }

    @Test
    void moHinhLoiThiCheDoLuat() {
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any())).thenThrow(new LoiMoHinh("ai-model không phản hồi", null));
        when(cheDoLuat.traLoi(any())).thenReturn(new KetQuaAgent("Câu mẫu", List.of(), List.of(), NguonTraLoi.CHE_DO_LUAT, false, false));
        TroLyDto.TraLoi tl = agent.gui(1, "Cho tôi xem đơn thuốc", null);
        assertThat(tl.nguon()).isEqualTo("CHE_DO_LUAT");
        assertThat(tl.traLoi().noiDung()).isEqualTo("Câu mẫu");
    }

    @Test
    void quaSoVongMaKhongTraLoiThiCheDoLuat() {
        when(moHinh.goi(anyList(), anyList(), anyInt(), anyDouble(), any())).thenReturn(goi("tim_bac_si", "{}"));
        when(boCongCu.chay(any(GoiCongCu.class), any())).thenReturn(thucThi(KetQuaCongCu.choMoHinh("Lỗi tham số")));
        when(cheDoLuat.traLoi(any())).thenReturn(new KetQuaAgent("Câu mẫu", List.of(), List.of(), NguonTraLoi.CHE_DO_LUAT, false, false));
        assertThat(agent.gui(1, "Tìm bác sĩ", null).nguon()).isEqualTo("CHE_DO_LUAT");
        verify(moHinh, times(3)).goi(anyList(), anyList(), anyInt(), anyDouble(), any());
        verify(boCongCu, times(2)).chay(any(GoiCongCu.class), any());
    }

    @Test
    void khongChoChonHoSoCuaNguoiKhac() {
        when(nguoiDung.hoSoCuaTaiKhoan(7L)).thenReturn(List.of());
        assertThatThrownBy(() -> agent.chonHoSo(1, 99)).isInstanceOf(LoiNghiepVuException.class);
        verify(hoiThoai, never()).ganHoSo(anyLong(), anyLong(), anyLong());
    }

    @Test
    void promptDungDinhDangDuLieuTrainVaChePii() {
        String s = AgentService.nguCanh(LocalDate.of(2026, 11, 20), LuatTroLyTest.KHOA.subList(0, 2));
        assertThat(s).isEqualTo("Hôm nay: 2026-11-20 (Thứ Sáu)\nCác khoa (id: tên): 1: " + LuatTroLyTest.KHOA.get(0).tenKhoa()
                + "; 2: " + LuatTroLyTest.KHOA.get(1).tenKhoa());
        assertThat(AgentService.MAU_HE_THONG).startsWith("Bạn là Trợ lý sức khỏe của bệnh viện TheHos").doesNotContain("{");
        List<TinNhanMoHinh> ds = AgentService.taoTinNhan(s, List.of(new TroLyDto.TinNhan(1, 1, false, "Email tôi là a.b@gmail.com",
                BAY_GIO, List.of())), "SĐT 0912 345 678, CCCD 001203004567");
        assertThat(ds).extracting(TinNhanMoHinh::role).containsExactly("system", "system", "user", "user");
        assertThat(ds.get(1).content()).isEqualTo(s);
        assertThat(ds.get(2).content()).isEqualTo("Email tôi là [đã ẩn]");
        assertThat(ds.getLast().content()).isEqualTo("SĐT [đã ẩn], CCCD [đã ẩn]");
    }

    @Test
    void moiTaiKhoanMotTinDangXuLy() {
        HangRaoVao hr = new HangRaoVao(CAU_HINH);
        try (HangRaoVao.Ve ve = hr.vao(7)) {
            assertThatThrownBy(() -> hr.vao(7)).isInstanceOf(LoiNghiepVuException.class);
            try (HangRaoVao.Ve a = hr.vao(8); HangRaoVao.Ve b = hr.vao(9)) {
                assertThatThrownBy(() -> hr.vao(10)).isInstanceOf(LoiNghiepVuException.class).hasMessageContaining("bận");
            }
        }
        hr.vao(7).close();
        assertThat(Instant.now()).isNotNull();
    }
}
