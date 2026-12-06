package vn.nhom6.his.trolyai.chung.services;

/** ai-model không trả lời được (lỗi mạng, quá giờ, HTTP lỗi, phản hồi sai định dạng) — bên gọi chuyển sang chế độ luật. */
public class LoiMoHinh extends RuntimeException {

    public LoiMoHinh(String moTa, Throwable nguyenNhan) {
        super(moTa, nguyenNhan);
    }
}
