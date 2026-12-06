package vn.nhom6.his.trolyai.agent.hangrao;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import org.springframework.stereotype.Component;
import vn.nhom6.his.shared.kernel.Loi;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;

/**
 * Guardrail đầu vào về tài nguyên (BR-23): mô hình chạy CPU, mỗi lúc một câu — mỗi tài khoản chỉ 1 tin đang xử lý, toàn
 * hệ thống tối đa {@code soTinDongThoi} tin; quá thì báo bận ngay thay vì để request chờ tới khi Cloudflare cắt.
 * (Độ dài ≤ 1000 ký tự kiểm bằng validation của DTO; luật cấp cứu ở {@link NhanDienCapCuu}.)
 */
@Component
public class HangRaoVao {

    private final Semaphore toanHeThong;
    private final Set<Long> dangXuLy = ConcurrentHashMap.newKeySet();

    public HangRaoVao(TroLyAiProperties cauHinh) {
        this.toanHeThong = new Semaphore(Math.max(1, cauHinh.soTinDongThoi()));
    }

    /** Dùng trong try-with-resources; đóng thì trả chỗ. */
    public Ve vao(long taiKhoanId) {
        if (!dangXuLy.add(taiKhoanId)) {
            throw Loi.xungDot("TRO_LY_DANG_TRA_LOI", "Trợ lý đang trả lời tin trước của bạn, vui lòng chờ.").ngoaiLe();
        }
        if (!toanHeThong.tryAcquire()) {
            dangXuLy.remove(taiKhoanId);
            throw Loi.xungDot("TRO_LY_BAN", "Trợ lý đang bận trả lời người khác, vui lòng thử lại sau ít phút.").ngoaiLe();
        }
        return () -> {
            toanHeThong.release();
            dangXuLy.remove(taiKhoanId);
        };
    }

    public interface Ve extends AutoCloseable {
        @Override
        void close();
    }
}
