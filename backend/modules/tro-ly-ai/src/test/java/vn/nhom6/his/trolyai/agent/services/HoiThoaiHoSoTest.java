package vn.nhom6.his.trolyai.agent.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.shared.kernel.LoiNghiepVuException;
import vn.nhom6.his.trolyai.entity.HoiThoai;
import vn.nhom6.his.trolyai.repository.HoiThoaiRepository;
import vn.nhom6.his.trolyai.repository.TinNhanRepository;

class HoiThoaiHoSoTest {
    private final HoiThoaiRepository hoiThoai = mock(HoiThoaiRepository.class);
    private final TinNhanRepository tinNhan = mock(TinNhanRepository.class);
    private final NguoiDungContracts nguoiDung = mock(NguoiDungContracts.class);
    private final HoiThoaiService service = new HoiThoaiService(hoiThoai, tinNhan, nguoiDung);

    @Test
    void khongMoHoiThoaiNeuHoSoKhongThuocTaiKhoan() {
        when(nguoiDung.hoSoCuaTaiKhoan(7L)).thenReturn(List.of());
        assertThatThrownBy(() -> service.moHoacTao(7L, 20L)).isInstanceOf(LoiNghiepVuException.class);
        verifyNoInteractions(hoiThoai, tinNhan);
    }

    @Test
    void saiHoSoHoacMatQuyenThiKhongDocLichSuVaKhongGhiTin() {
        HoiThoai h = new HoiThoai();
        h.setTaiKhoanId(7L);
        h.setHoSoId(20L);
        when(hoiThoai.khoaGhi(3L)).thenReturn(Optional.of(h));
        when(nguoiDung.hoSoCuaTaiKhoan(7L)).thenReturn(List.of());
        assertThatThrownBy(() -> service.luuCauHoi(3, 7, "Xin chào", 6, 21L)).isInstanceOf(LoiNghiepVuException.class);
        assertThatThrownBy(() -> service.luuCauHoi(3, 7, "Xin chào", 6, 20L)).isInstanceOf(LoiNghiepVuException.class);
        assertThatThrownBy(() -> service.ganHoSo(3, 7, 21)).isInstanceOf(LoiNghiepVuException.class);
        verifyNoInteractions(tinNhan);
    }
}
