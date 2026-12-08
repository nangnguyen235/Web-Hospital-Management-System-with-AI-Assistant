package vn.nhom6.his.trolyai.agent.services;

/**
 * Memory của một phiên chat ({@code tl_hoi_thoai.ngu_canh}, BR-23): hồ sơ đang chọn (đã kiểm thuộc tài khoản), khoa và
 * bác sĩ vừa nhắc tới — để câu sau như "còn lịch không?" hiểu đúng ngữ cảnh. Không chứa họ tên, CCCD.
 */
public record NguCanhPhien(Long hoSoId, Integer khoaId, Long bacSiId) {

    public static final NguCanhPhien TRONG = new NguCanhPhien(null, null, null);

    public NguCanhPhien voiHoSo(Long id) {
        return new NguCanhPhien(id, khoaId, bacSiId);
    }

    public NguCanhPhien voiKhoa(Integer id) {
        return new NguCanhPhien(hoSoId, id, bacSiId);
    }

    public NguCanhPhien voiBacSi(Long id) {
        return new NguCanhPhien(hoSoId, khoaId, id);
    }
}
