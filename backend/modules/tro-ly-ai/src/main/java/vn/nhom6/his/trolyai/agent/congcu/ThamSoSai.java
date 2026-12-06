package vn.nhom6.his.trolyai.agent.congcu;

/** Tham số mô hình đưa không hợp lệ — trả mô tả lỗi cho mô hình (nó có thể gọi lại), không ném ra ngoài agent. */
public class ThamSoSai extends RuntimeException {

    public ThamSoSai(String moTa) {
        super(moTa);
    }
}
