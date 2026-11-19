package vn.nhom6.his.trolyai.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.nhom6.his.trolyai.constant.TrangThaiHoiThoai;
import vn.nhom6.his.trolyai.entity.HoiThoai;

public interface HoiThoaiRepository extends JpaRepository<HoiThoai, Long> {

    Optional<HoiThoai> findFirstByTaiKhoanIdAndTrangThaiOrderByIdDesc(Long taiKhoanId, TrangThaiHoiThoai trangThai);

    /** Khóa dòng hội thoại khi thêm tin — hai tin gửi cùng lúc không trùng {@code so_thu_tu}. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HoiThoai h where h.id = :id")
    Optional<HoiThoai> khoaGhi(@Param("id") Long id);
}
