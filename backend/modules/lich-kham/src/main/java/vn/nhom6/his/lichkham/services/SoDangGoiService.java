package vn.nhom6.his.lichkham.services;

import java.util.List;
import org.springframework.data.domain.PageRequest;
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

    public SoDangGoiDto lay(long lichKhamId) {
        LichKhamBacSi lich = lichKhamRepository.findByIdAndDaXoaFalse(lichKhamId)
                .orElseThrow(() -> Loi.khongTimThay("lịch khám").ngoaiLe());
        PhongInfo phong = danhMuc.layPhong(lich.getPhongId()).orElse(null);
        int moc = lich.getSoDangGoi();
        int hienTai = moc > 0 && !phieuRepository.choGoi(lichKhamId, moc).isEmpty() ? moc : 0;
        return new SoDangGoiDto(lich.getId(), hienTai, hienTai == 0 ? List.of() : List.of(hienTai),
                phieuRepository.soCho(lichKhamId, moc, PageRequest.of(0, 5)),
                phong == null ? "" : phong.tenPhong(), phong == null ? "" : phong.tenKhoa(), lich.getNgay(), lich.getBuoi());
    }
}
