package vn.nhom6.his.trolyai.repository;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.nhom6.his.trolyai.entity.TinNhan;

public interface TinNhanRepository extends JpaRepository<TinNhan, Long> {

    /** N tin gần nhất (mới → cũ). */
    List<TinNhan> findByHoiThoaiIdOrderBySoThuTuDesc(Long hoiThoaiId, Pageable pageable);
}
