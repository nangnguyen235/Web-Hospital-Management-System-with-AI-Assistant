package vn.nhom6.his.trolyai.agent.congcu;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.trolyai.agent.services.NguCanhPhien;
import vn.nhom6.his.trolyai.rag.constant.PhamVi;

/**
 * Ngữ cảnh của MỘT tin nhắn, do backend dựng từ JWT và memory — công cụ lấy danh tính ở đây, không từ tham số mô hình.
 * {@code phien} đổi được trong lúc chạy (công cụ ghi khoa, bác sĩ, hồ sơ vừa dùng); agent lưu lại sau khi trả lời.
 */
public final class NguCanhCongCu {

    private final long taiKhoanId;
    private final List<PhamVi> phamVi;
    private final LocalDate homNay;
    private final List<KhoaTroLy> dsKhoa;
    private final String cauHoi;
    private final String cauTruoc;
    private final Instant hetHan;
    private NguCanhPhien phien;

    public NguCanhCongCu(long taiKhoanId, List<PhamVi> phamVi, LocalDate homNay, List<KhoaTroLy> dsKhoa, String cauHoi,
                         String cauTruoc, NguCanhPhien phien, Instant hetHan) {
        this.taiKhoanId = taiKhoanId;
        this.phamVi = List.copyOf(phamVi);
        this.homNay = homNay;
        this.dsKhoa = List.copyOf(dsKhoa);
        this.cauHoi = cauHoi;
        this.cauTruoc = cauTruoc;
        this.phien = phien == null ? NguCanhPhien.TRONG : phien;
        this.hetHan = hetHan;
    }

    public long taiKhoanId() {
        return taiKhoanId;
    }

    public List<PhamVi> phamVi() {
        return phamVi;
    }

    public LocalDate homNay() {
        return homNay;
    }

    public List<KhoaTroLy> dsKhoa() {
        return dsKhoa;
    }

    public String cauHoi() {
        return cauHoi;
    }

    public String cauTruoc() {
        return cauTruoc;
    }

    public NguCanhPhien phien() {
        return phien;
    }

    public void capNhatPhien(NguCanhPhien moi) {
        this.phien = moi;
    }

    /** Thời gian còn lại của tin nhắn (BR-23: tổng ≤ 45 giây). */
    public Duration conLai() {
        return Duration.between(Instant.now(), hetHan);
    }

    public Optional<KhoaTroLy> khoa(Integer id) {
        return id == null ? Optional.empty() : dsKhoa.stream().filter(k -> k.id() == id).findFirst();
    }

    public String tenKhoa(Integer id) {
        return khoa(id).map(KhoaTroLy::tenKhoa).orElse("");
    }
}
