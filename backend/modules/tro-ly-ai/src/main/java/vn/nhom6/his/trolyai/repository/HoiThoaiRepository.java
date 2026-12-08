package vn.nhom6.his.trolyai.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.nhom6.his.trolyai.constant.TrangThaiHoiThoai;
import vn.nhom6.his.trolyai.entity.HoiThoai;

public interface HoiThoaiRepository extends JpaRepository<HoiThoai, Long> {

    Optional<HoiThoai> findFirstByTaiKhoanIdAndHoSoIdIsNullAndTrangThaiOrderByIdDesc(Long taiKhoanId, TrangThaiHoiThoai trangThai);

    @Modifying
    @Query(value = """
            INSERT INTO tl_hoi_thoai (tai_khoan_id, ho_so_id, trang_thai, so_thu_tu_lon_nhat, ngay_tao, ngay_cap_nhat)
            VALUES (:tk, :hs, 'DANG_MO', 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
            ON DUPLICATE KEY UPDATE id = id
            """, nativeQuery = true)
    void baoDamHoiThoaiMo(@Param("tk") long taiKhoanId, @Param("hs") long hoSoId);

    @Query(value = "SELECT * FROM tl_hoi_thoai WHERE tai_khoan_id = :tk AND ho_so_dang_mo = :hs FOR UPDATE", nativeQuery = true)
    Optional<HoiThoai> timHoiThoaiHoSoDangMo(@Param("tk") long taiKhoanId, @Param("hs") long hoSoId);

    /** Khóa dòng hội thoại khi thêm tin — hai tin gửi cùng lúc không trùng {@code so_thu_tu}. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HoiThoai h where h.id = :id")
    Optional<HoiThoai> khoaGhi(@Param("id") Long id);
}
