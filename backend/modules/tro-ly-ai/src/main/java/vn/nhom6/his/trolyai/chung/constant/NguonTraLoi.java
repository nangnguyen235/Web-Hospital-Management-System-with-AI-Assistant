package vn.nhom6.his.trolyai.chung.constant;

/** Câu trả lời của trợ lý đến từ đâu — trả cho frontend để demo và để đo tỷ lệ phải chạy chế độ luật. */
public enum NguonTraLoi {
    /** Mô hình nhóm tự fine-tune chạy trong container ai-model (có thể kèm kết quả công cụ). */
    MO_HINH_NOI_BO,
    /** Câu cố định của luật cấp cứu — không gọi mô hình. */
    QUY_TAC,
    /** ai-model lỗi hoặc quá giờ — backend tự chọn công cụ theo từ khóa, trả câu mẫu kèm thẻ. */
    CHE_DO_LUAT
}
