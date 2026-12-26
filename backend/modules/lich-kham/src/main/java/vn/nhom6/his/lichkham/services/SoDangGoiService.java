package vn.nhom6.his.lichkham.services;

import java.util.List;
import java.util.HashSet;
import vn.nhom6.his.contracts.hosobenhan.HoSoBenhAnContracts;
import vn.nhom6.his.lichkham.entity.PhieuDatKham;
import vn.nhom6.his.lichkham.repository.PhieuDatKhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts;
import vn.nhom6.his.contracts.danhmuc.PhongInfo;
import vn.nhom6.his.lichkham.dto.SoDangGoiDto;
import vn.nhom6.his.lichkham.entity.LichKhamBacSi;
import vn.nhom6.his.lichkham.repository.LichKhamBacSiRepository;
import vn.nhom6.his.shared.kernel.Loi;

/** Màn hình số đang gọi công khai (FR-BN-10, BR-15). Hỏi DanhMuc tên phòng/khoa qua Contracts. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SoDangGoiService {

    private final PhieuDatKhamRepository phieuRepository;

    private final LichKhamBacSiRepository lichKhamRepository;
    private final DanhMucContracts danhMuc;

    private final HoSoBenhAnContracts hoSoBenhAn;

    public List<PhieuDatKham> hangDoi(long lichId, int tu) {
        var daNhan = new HashSet<>(hoSoBenhAn.phieuDaNhanKham(lichId));
        return phieuRepository.choGoi(lichId, Math.max(1, tu)).stream()
                .filter(p -> !daNhan.contains(p.getId())).toList();
    }

    public SoDangGoiDto lay(long lichKhamId) {
        LichKhamBacSi lich = lichKhamRepository.findByIdAndDaXoaFalse(lichKhamId)
                .orElseThrow(() -> Loi.khongTimThay("lịch khám").ngoaiLe());
        PhongInfo phong = danhMuc.layPhong(lich.getPhongId()).orElse(null);
        int moc = lich.getSoDangGoi();
        var cho = hangDoi(lichKhamId, moc);
        int hienTai = !cho.isEmpty() && cho.getFirst().getSoThuTu() == moc ? moc : 0;
        return new SoDangGoiDto(lich.getId(), hienTai, hienTai == 0 ? List.of() : List.of(hienTai),
                cho.stream().map(PhieuDatKham::getSoThuTu).filter(n -> n > moc).limit(5).toList(),
                phong == null ? "" : phong.tenPhong(), phong == null ? "" : phong.tenKhoa(), lich.getNgay(), lich.getBuoi());
    }
}
