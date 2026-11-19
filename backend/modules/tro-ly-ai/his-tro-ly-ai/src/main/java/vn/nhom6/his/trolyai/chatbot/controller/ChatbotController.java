package vn.nhom6.his.trolyai.chatbot.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.trolyai.chatbot.dto.ChatbotDto;
import vn.nhom6.his.trolyai.chatbot.services.ChatbotService;

/** AI 1 – Chatbot của bệnh nhân (FR-BN-17, BR-23). Hội thoại của tài khoản khác → 404. */
@RestController
@RequestMapping("/api/tro-ly-ai/hoi-thoai")
@PreAuthorize("hasRole('BENH_NHAN')")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;

    /** Mở hội thoại đang mở gần nhất (chưa có thì tạo) kèm 50 tin gần nhất. */
    @PostMapping
    public ChatbotDto.HoiThoai mo() {
        return chatbotService.mo();
    }

    /** Gửi một tin, nhận câu trả lời + khoa gợi ý (nếu có). Mô hình chạy trên CPU nên có thể mất 5–60 giây. */
    @PostMapping("/{id}/tin-nhan")
    public ChatbotDto.TraLoi gui(@PathVariable long id, @Valid @RequestBody ChatbotDto.GuiTinNhan body) {
        return chatbotService.gui(id, body.noiDung());
    }

    /** Đóng hội thoại → DA_DONG; lần mở sau tạo hội thoại mới. */
    @PostMapping("/{id}/dong")
    public ResponseEntity<Void> dong(@PathVariable long id) {
        chatbotService.dong(id);
        return ResponseEntity.noContent().build();
    }
}
