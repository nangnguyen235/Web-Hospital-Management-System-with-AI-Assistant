package vn.nhom6.his.trolyai.agent.congcu;

/**
 * Một công cụ của agent (BR-23) — adapter CHỈ ĐỌC tới nghiệp vụ qua {@code *-contracts}. Tên khớp {@code name} trong
 * {@code tro-ly-ai/cong-cu.json} (BoCongCu kiểm khi khởi động). Danh tính (tài khoản, hồ sơ, phạm vi) lấy từ
 * {@link NguCanhCongCu}, KHÔNG lấy từ tham số của mô hình. Gói này không được dùng repository, entity, JPA (KienTrucTests).
 */
public interface CongCu {

    String ten();

    /** @throws ThamSoSai tham số sai kiểu, sai enum, id không tồn tại, khoảng ngày quá dài */
    KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc);
}
