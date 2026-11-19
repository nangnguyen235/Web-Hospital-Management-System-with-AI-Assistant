package vn.nhom6.his.trolyai.chung.services;

/** Một tin gửi cho mô hình theo chuẩn OpenAI: {@code role} = system | user | assistant. */
public record TinNhanMoHinh(String role, String content) {
}
