package vn.nhom6.his.trolyai.chatbot.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.shared.kernel.CurrentUser;
import vn.nhom6.his.trolyai.chatbot.dto.ChatbotDto;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;
import vn.nhom6.his.trolyai.chung.services.TinNhanMoHinh;
import vn.nhom6.his.trolyai.chung.services.TroLyMoHinhService;
import vn.nhom6.his.trolyai.chung.services.VanBan;

/**
 * AI 1 – Chatbot (FR-BN-17, BR-23). Thứ tự: lưu câu hỏi → luật cấp cứu → backend chọn khoa → mô hình viết câu trả lời
 * (nội bộ, lỗi thì Gemini) → lưu câu trả lời. Mô hình KHÔNG ghi CSDL; đặt khám đi qua trang đặt khám có sẵn.
 */
@Service
@RequiredArgsConstructor
public class ChatbotService {

    /** Khung prompt dùng chung với dữ liệu train (ai/chatbot/chuan_bi_du_lieu.py đọc đúng file này). */
    static final String MAU_HE_THONG = docTaiNguyen("tro-ly-ai/chatbot-he-thong.txt");
    static final String KHONG_XAC_DINH = "Chưa xác định";
    static final String KHONG_CO_TAI_LIEU = "(không có)";
    static final String TRA_LOI_CAP_CUU = "Các dấu hiệu bạn mô tả có thể nguy hiểm. Hãy gọi ngay 115 hoặc đến khoa cấp cứu "
            + "của cơ sở y tế gần nhất, không chờ đặt lịch khám thông thường. Nếu có người bên cạnh, hãy nhờ họ hỗ trợ bạn.";
    static final String TRA_LOI_KHI_BAN = "Xin lỗi, trợ lý AI đang tạm bận nên chưa trả lời chi tiết được.";

    private final CurrentUser currentUser;
    private final HoiThoaiService hoiThoaiService;
    private final GoiYKhoaService goiYKhoaService;
    private final TroLyMoHinhService moHinh;
    private final TroLyAiProperties cauHinh;

    public ChatbotDto.HoiThoai mo() {
        return hoiThoaiService.moHoacTao(currentUser.taiKhoanId());
    }

    public void dong(long hoiThoaiId) {
        hoiThoaiService.dong(hoiThoaiId, currentUser.taiKhoanId());
    }

    public ChatbotDto.TraLoi gui(long hoiThoaiId, String noiDung) {
        String cau = noiDung.strip();
        HoiThoaiService.CauHoiDaLuu daLuu = hoiThoaiService.luuCauHoi(hoiThoaiId, currentUser.taiKhoanId(), cau,
                cauHinh.soTinNhanNguCanh());

        if (NhanDienCapCuu.laCapCuu(cau)) {
            return new ChatbotDto.TraLoi(daLuu.cauHoi(), hoiThoaiService.luuTraLoi(hoiThoaiId, TRA_LOI_CAP_CUU), null, true,
                    NguonTraLoi.QUY_TAC.name());
        }

        List<KhoaTroLy> dsKhoa = goiYKhoaService.danhSachKhoa();
        String cauTruoc = daLuu.lichSu().reversed().stream().filter(t -> !t.laTroLy()).map(ChatbotDto.TinNhan::noiDung)
                .findFirst().orElse(null);
        Optional<KhoaTroLy> khoa = goiYKhoaService.goiY(dsKhoa, cau, cauTruoc);
        Optional<TroLyMoHinhService.KetQua> kq = moHinh.hoi(taoTinNhan(dsKhoa, khoa, daLuu.lichSu(), cau));

        String traLoi = kq.map(TroLyMoHinhService.KetQua::noiDung).orElseGet(() -> traLoiKhiBan(khoa));
        String nguon = kq.map(k -> k.nguon().name()).orElse(NguonTraLoi.QUY_TAC.name());
        ChatbotDto.GoiYKhoa goiY = khoa.map(k -> new ChatbotDto.GoiYKhoa(k.id(), k.tenKhoa())).orElse(null);
        return new ChatbotDto.TraLoi(daLuu.cauHoi(), hoiThoaiService.luuTraLoi(hoiThoaiId, traLoi), goiY, false, nguon);
    }

    /** Đúng định dạng dữ liệu train: system (khung + khoa) → lịch sử → câu hỏi. SĐT, CCCD, email bị che trước khi gửi. */
    static List<TinNhanMoHinh> taoTinNhan(List<KhoaTroLy> dsKhoa, Optional<KhoaTroLy> khoa, List<ChatbotDto.TinNhan> lichSu,
                                          String cau) {
        List<TinNhanMoHinh> ds = new ArrayList<>();
        ds.add(new TinNhanMoHinh("system", heThong(dsKhoa.stream().map(KhoaTroLy::tenKhoa).toList(),
                khoa.map(KhoaTroLy::tenKhoa).orElse(null), List.of())));
        for (ChatbotDto.TinNhan t : lichSu) {
            ds.add(new TinNhanMoHinh(t.laTroLy() ? "assistant" : "user", VanBan.anThongTinCaNhan(t.noiDung())));
        }
        ds.add(new TinNhanMoHinh("user", VanBan.anThongTinCaNhan(cau)));
        return ds;
    }

    /** Giống hàm he_thong() của ai/chatbot/chuan_bi_du_lieu.py — đổi một bên thì đổi bên kia và train lại. */
    static String heThong(List<String> tenKhoa, String khoaGoiY, List<String> taiLieu) {
        return MAU_HE_THONG
                .replace("{DANH_SACH_KHOA}", String.join("; ", tenKhoa))
                .replace("{KHOA_GOI_Y}", khoaGoiY != null ? khoaGoiY : KHONG_XAC_DINH)
                .replace("{TAI_LIEU}", taiLieu.isEmpty() ? KHONG_CO_TAI_LIEU
                        : taiLieu.stream().map(d -> "- " + d).collect(Collectors.joining("\n")))
                .strip();
    }

    private static String traLoiKhiBan(Optional<KhoaTroLy> khoa) {
        return khoa.map(k -> TRA_LOI_KHI_BAN + " Với mô tả của bạn, bạn có thể tham khảo khám tại khoa " + k.tenKhoa()
                        + " — bấm nút gợi ý bên dưới để xem bác sĩ và đặt khám.")
                .orElse(TRA_LOI_KHI_BAN + " Bạn vui lòng thử lại sau ít phút hoặc xem trang Tìm bác sĩ để đặt khám.");
    }

    private static String docTaiNguyen(String duongDan) {
        try (InputStream in = ChatbotService.class.getClassLoader().getResourceAsStream(duongDan)) {
            if (in == null) {
                throw new IllegalStateException("Thiếu tài nguyên " + duongDan);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
