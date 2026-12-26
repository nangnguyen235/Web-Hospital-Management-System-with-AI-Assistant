package vn.nhom6.his.hosobenhan.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.nhom6.his.hosobenhan.constant.TrangThaiBenhAn;
import vn.nhom6.his.hosobenhan.entity.BenhAn;

public interface BenhAnRepository extends JpaRepository<BenhAn, Long> {

    Optional<BenhAn> findByPhieuDatKhamId(Long phieuDatKhamId);

    @org.springframework.data.jpa.repository.Query("""
            select b.phieuDatKhamId from BenhAn b where b.lichKhamId = ?1 and b.daXoa = false and b.trangThai <> ?2
            """)
    List<Long> phieuDaNhanKham(Long lichId, TrangThaiBenhAn choKham);

    List<BenhAn> findByLichKhamIdAndDaXoaFalse(Long lichKhamId);

    List<BenhAn> findByBenhNhanIdAndDaXoaFalseOrderByIdDesc(Long benhNhanId);

    List<BenhAn> findByHoSoIdAndDaXoaFalseOrderByIdDesc(Long hoSoId);

    List<BenhAn> findByLichKhamIdInAndTrangThaiAndDaXoaFalse(Collection<Long> lichKhamIds, TrangThaiBenhAn trangThai);
}
