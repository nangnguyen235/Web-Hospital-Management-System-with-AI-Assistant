package vn.nhom6.his.trolyai.rag.constant;

import java.util.List;
import vn.nhom6.his.shared.kernel.VaiTro;

/**
 * Phạm vi tài liệu RAG (tong-quan-du-an.md mục 7). Phạm vi lấy từ vai trò trong JWT, KHÔNG lấy từ client hay LLM;
 * ai-model giữ mỗi phạm vi một chỉ mục FAISS nên đoạn ngoài phạm vi không bao giờ được chấm điểm.
 */
public enum PhamVi {
    CONG_KHAI,
    BAC_SI,
    NOI_BO;

    public static List<PhamVi> duocTruyXuat(VaiTro vaiTro) {
        return switch (vaiTro) {
            case BENH_NHAN, DIEU_DUONG -> List.of(CONG_KHAI);
            case BAC_SI -> List.of(CONG_KHAI, BAC_SI);
            case QUAN_TRI -> List.of(CONG_KHAI, BAC_SI, NOI_BO);
        };
    }
}
