package vn.nhom6.his.trolyai.chung.constant;

/** Câu trả lời của trợ lý đến từ đâu — trả cho frontend để demo và để đo tỷ lệ phải dùng dự phòng. */
public enum NguonTraLoi {
    /** Mô hình nhóm tự fine-tune chạy trong container ai-model. */
    MO_HINH_NOI_BO,
    /** Gemini dự phòng khi mô hình nội bộ lỗi. */
    GEMINI,
    /** Câu cố định do backend trả (cấp cứu, mô hình không trả lời được) — không gọi mô hình. */
    QUY_TAC
}
