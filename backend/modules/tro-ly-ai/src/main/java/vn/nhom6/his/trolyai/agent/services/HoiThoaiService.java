package vn.nhom6.his.trolyai.agent.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.nhom6.his.shared.kernel.Loi;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.constant.TrangThaiHoiThoai;
import vn.nhom6.his.trolyai.entity.HoiThoai;
import vn.nhom6.his.trolyai.entity.TinNhan;
import vn.nhom6.his.trolyai.repository.HoiThoaiRepository;
import vn.nhom6.his.trolyai.repository.TinNhanRepository;

/**
 * Ghi {@code tl_hoi_thoai}, {@code tl_tin_nhan} (memory ngắn hạn + ngữ cảnh phiên). Câu hỏi và câu trả lời lưu ở HAI
 * transaction ngắn: chờ mô hình (tới 45 giây) nằm ngoài transaction để không giữ khóa dòng hội thoại.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class HoiThoaiService {

    private static final int SO_TIN_HIEN_THI = 50;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<TroLyDto.The>> KIEU_THE = new TypeReference<>() {
    };

    private final HoiThoaiRepository hoiThoaiRepository;
    private final TinNhanRepository tinNhanRepository;
    private final NguoiDungContracts nguoiDung;

    /** Hội thoại đang mở gần nhất của tài khoản (chưa có thì tạo) kèm 50 tin gần nhất. */
    public TroLyDto.HoiThoai moHoacTao(long taiKhoanId, Long hoSoId) {
        if (hoSoId != null) {
            kiemTraQuyenHoSo(taiKhoanId, hoSoId);
            hoiThoaiRepository.baoDamHoiThoaiMo(taiKhoanId, hoSoId);
            var h = hoiThoaiRepository.timHoiThoaiHoSoDangMo(taiKhoanId, hoSoId).orElseThrow();
            return new TroLyDto.HoiThoai(h.getId(), h.getTrangThai().name(), hoSoId, ganNhat(h.getId(), SO_TIN_HIEN_THI));
        }
        HoiThoai h = hoiThoaiRepository.findFirstByTaiKhoanIdAndHoSoIdIsNullAndTrangThaiOrderByIdDesc(taiKhoanId, TrangThaiHoiThoai.DANG_MO)
                .orElseGet(() -> {
                    HoiThoai moi = new HoiThoai();
                    moi.setTaiKhoanId(taiKhoanId);
                    return hoiThoaiRepository.save(moi);
                });
        return new TroLyDto.HoiThoai(h.getId(), h.getTrangThai().name(), docPhien(h).hoSoId(), ganNhat(h.getId(), SO_TIN_HIEN_THI));
    }

    /** Lưu câu của bệnh nhân; trả kèm {@code soTinNguCanh} tin ngay trước nó (cũ → mới) và ngữ cảnh phiên. */
    public CauHoiDaLuu luuCauHoi(long hoiThoaiId, long taiKhoanId, String noiDung, int soTinNguCanh, Long hoSoId) {
        HoiThoai h = khoaCuaToi(hoiThoaiId, taiKhoanId);
        if (!Objects.equals(hoSoId, h.getHoSoId())) {
            throw Loi.khongTimThay("cuộc trò chuyện của hồ sơ").ngoaiLe();
        }
        if (hoSoId != null) {
            kiemTraQuyenHoSo(taiKhoanId, hoSoId);
        }
        if (h.getTrangThai() == TrangThaiHoiThoai.DA_DONG) {
            throw new Loi("HOI_THOAI_DA_DONG", "Cuộc trò chuyện đã đóng, vui lòng mở cuộc trò chuyện mới.").ngoaiLe();
        }
        List<TroLyDto.TinNhan> lichSu = ganNhat(h.getId(), soTinNguCanh);
        var phien = docPhien(h);
        return new CauHoiDaLuu(dto(them(h, noiDung, false, null, null)), lichSu, hoSoId == null ? phien : phien.voiHoSo(hoSoId));
    }

    /** Lưu câu trả lời kèm thẻ, nhật ký công cụ và ngữ cảnh phiên mới. */
    public TroLyDto.TinNhan luuTraLoi(long hoiThoaiId, String noiDung, List<TroLyDto.The> the, List<NhatKyCongCu> nhatKy,
                                      NguCanhPhien phien) {
        HoiThoai h = hoiThoaiRepository.khoaGhi(hoiThoaiId).orElseThrow(() -> Loi.khongTimThay("cuộc trò chuyện").ngoaiLe());
        if (h.getHoSoId() != null) {
            kiemTraQuyenHoSo(h.getTaiKhoanId(), h.getHoSoId());
        }
        if (phien != null) {
            h.setNguCanh(JSON.writeValueAsString(phien));
        }
        return dto(them(h, noiDung, true, the.isEmpty() ? null : JSON.writeValueAsString(the),
                nhatKy.isEmpty() ? null : JSON.writeValueAsString(nhatKy)));
    }

    /** Chọn hồ sơ cho phiên — bên gọi đã kiểm hồ sơ thuộc tài khoản. */
    public void ganHoSo(long hoiThoaiId, long taiKhoanId, long hoSoId) {
        HoiThoai h = khoaCuaToi(hoiThoaiId, taiKhoanId);
        if (h.getHoSoId() != null && h.getHoSoId() != hoSoId) {
            throw Loi.khongTimThay("cuộc trò chuyện của hồ sơ").ngoaiLe();
        }
        h.setNguCanh(JSON.writeValueAsString(docPhien(h).voiHoSo(hoSoId)));
    }

    private void kiemTraQuyenHoSo(long taiKhoanId, long hoSoId) {
        if (nguoiDung.hoSoCuaTaiKhoan(taiKhoanId).stream().noneMatch(h -> h.id() == hoSoId)) {
            throw Loi.khongTimThay("hồ sơ").ngoaiLe();
        }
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

    private TinNhan them(HoiThoai h, String noiDung, boolean laTroLy, String the, String congCu) {
        int so = h.getSoThuTuLonNhat() + 1;
        h.setSoThuTuLonNhat(so);
        TinNhan t = new TinNhan();
        t.setHoiThoaiId(h.getId());
        t.setNoiDung(noiDung);
        t.setSoThuTu(so);
        t.setLaTroLy(laTroLy);
        t.setThe(the);
        t.setCongCu(congCu);
        return tinNhanRepository.save(t);
    }

    private List<TroLyDto.TinNhan> ganNhat(long hoiThoaiId, int soTin) {
        if (soTin <= 0) {
            return List.of();
        }
        List<TroLyDto.TinNhan> ds = new ArrayList<>(tinNhanRepository
                .findByHoiThoaiIdOrderBySoThuTuDesc(hoiThoaiId, PageRequest.of(0, soTin)).stream().map(HoiThoaiService::dto).toList());
        return ds.reversed();
    }

    static NguCanhPhien docPhien(HoiThoai h) {
        if (h.getNguCanh() == null || h.getNguCanh().isBlank()) {
            return NguCanhPhien.TRONG;
        }
        try {
            return JSON.readValue(h.getNguCanh(), NguCanhPhien.class);
        } catch (JacksonException e) {
            return NguCanhPhien.TRONG;
        }
    }

    private static TroLyDto.TinNhan dto(TinNhan t) {
        List<TroLyDto.The> the = List.of();
        if (t.getThe() != null && !t.getThe().isBlank()) {
            try {
                the = JSON.readValue(t.getThe(), KIEU_THE);
            } catch (JacksonException e) {
                the = List.of();
            }
        }
        return new TroLyDto.TinNhan(t.getId(), t.getSoThuTu(), t.isLaTroLy(), t.getNoiDung(), t.getNgayTao(), the);
    }

    public record CauHoiDaLuu(TroLyDto.TinNhan cauHoi, List<TroLyDto.TinNhan> lichSu, NguCanhPhien phien) {
    }

    /** Một dòng nhật ký kiểm toán: tên công cụ, trạng thái (OK | LOI_THAM_SO | LOI), thời gian ms — không có tham số. */
    public record NhatKyCongCu(String ten, String trangThai, long ms) {
    }
}
