package vn.nhom6.his.trolyai.chatbot.services;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.nhom6.his.shared.kernel.Loi;
import vn.nhom6.his.trolyai.chatbot.dto.ChatbotDto;
import vn.nhom6.his.trolyai.constant.TrangThaiHoiThoai;
import vn.nhom6.his.trolyai.entity.HoiThoai;
import vn.nhom6.his.trolyai.entity.TinNhan;
import vn.nhom6.his.trolyai.repository.HoiThoaiRepository;
import vn.nhom6.his.trolyai.repository.TinNhanRepository;

/**
 * Ghi {@code tl_hoi_thoai}, {@code tl_tin_nhan}. Câu hỏi và câu trả lời lưu ở HAI transaction ngắn: chờ mô hình
 * (5–60 giây) nằm ngoài transaction để không giữ khóa dòng hội thoại.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class HoiThoaiService {

    private static final int SO_TIN_HIEN_THI = 50;

    private final HoiThoaiRepository hoiThoaiRepository;
    private final TinNhanRepository tinNhanRepository;

    /** Hội thoại đang mở gần nhất của tài khoản (chưa có thì tạo) kèm 50 tin gần nhất. */
    public ChatbotDto.HoiThoai moHoacTao(long taiKhoanId) {
        HoiThoai h = hoiThoaiRepository.findFirstByTaiKhoanIdAndTrangThaiOrderByIdDesc(taiKhoanId, TrangThaiHoiThoai.DANG_MO)
                .orElseGet(() -> {
                    HoiThoai moi = new HoiThoai();
                    moi.setTaiKhoanId(taiKhoanId);
                    return hoiThoaiRepository.save(moi);
                });
        return new ChatbotDto.HoiThoai(h.getId(), h.getTrangThai().name(), ganNhat(h.getId(), SO_TIN_HIEN_THI));
    }

    /** Lưu câu của bệnh nhân; trả kèm {@code soTinNguCanh} tin ngay trước nó (cũ → mới) làm ngữ cảnh cho mô hình. */
    public CauHoiDaLuu luuCauHoi(long hoiThoaiId, long taiKhoanId, String noiDung, int soTinNguCanh) {
        HoiThoai h = khoaCuaToi(hoiThoaiId, taiKhoanId);
        if (h.getTrangThai() == TrangThaiHoiThoai.DA_DONG) {
            throw new Loi("HOI_THOAI_DA_DONG", "Cuộc trò chuyện đã đóng, vui lòng mở cuộc trò chuyện mới.").ngoaiLe();
        }
        List<ChatbotDto.TinNhan> lichSu = ganNhat(h.getId(), soTinNguCanh);
        return new CauHoiDaLuu(dto(them(h, noiDung, false)), lichSu);
    }

    public ChatbotDto.TinNhan luuTraLoi(long hoiThoaiId, String noiDung) {
        HoiThoai h = hoiThoaiRepository.khoaGhi(hoiThoaiId).orElseThrow(() -> Loi.khongTimThay("cuộc trò chuyện").ngoaiLe());
        return dto(them(h, noiDung, true));
    }

    public void dong(long hoiThoaiId, long taiKhoanId) {
        khoaCuaToi(hoiThoaiId, taiKhoanId).setTrangThai(TrangThaiHoiThoai.DA_DONG);
    }

    /** Hội thoại của tài khoản khác trả 404 như không tồn tại (rule 3 — không lộ dữ liệu người khác). */
    private HoiThoai khoaCuaToi(long hoiThoaiId, long taiKhoanId) {
        return hoiThoaiRepository.khoaGhi(hoiThoaiId)
                .filter(h -> h.getTaiKhoanId() == taiKhoanId)
                .orElseThrow(() -> Loi.khongTimThay("cuộc trò chuyện").ngoaiLe());
    }

    private TinNhan them(HoiThoai h, String noiDung, boolean laTroLy) {
        int so = h.getSoThuTuLonNhat() + 1;
        h.setSoThuTuLonNhat(so);
        TinNhan t = new TinNhan();
        t.setHoiThoaiId(h.getId());
        t.setNoiDung(noiDung);
        t.setSoThuTu(so);
        t.setLaTroLy(laTroLy);
        return tinNhanRepository.save(t);
    }

    private List<ChatbotDto.TinNhan> ganNhat(long hoiThoaiId, int soTin) {
        if (soTin <= 0) {
            return List.of();
        }
        List<ChatbotDto.TinNhan> ds = new ArrayList<>(tinNhanRepository
                .findByHoiThoaiIdOrderBySoThuTuDesc(hoiThoaiId, PageRequest.of(0, soTin)).stream().map(HoiThoaiService::dto).toList());
        return ds.reversed();
    }

    private static ChatbotDto.TinNhan dto(TinNhan t) {
        return new ChatbotDto.TinNhan(t.getId(), t.getSoThuTu(), t.isLaTroLy(), t.getNoiDung(), t.getNgayTao());
    }

    public record CauHoiDaLuu(ChatbotDto.TinNhan cauHoi, List<ChatbotDto.TinNhan> lichSu) {
    }
}
