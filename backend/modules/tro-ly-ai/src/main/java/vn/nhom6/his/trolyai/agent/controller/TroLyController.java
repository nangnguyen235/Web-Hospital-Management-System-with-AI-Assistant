package vn.nhom6.his.trolyai.agent.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.services.AgentService;

/** Trợ lý sức khỏe AI 1 của bệnh nhân (FR-BN-17, BR-23). Hội thoại, hồ sơ của tài khoản khác → 404. */
@RestController
@RequestMapping("/api/tro-ly-ai/hoi-thoai")
@PreAuthorize("hasRole('BENH_NHAN')")
@RequiredArgsConstructor
public class TroLyController {

    private final AgentService agentService;

    @GetMapping("/chat-tu-do")
    public boolean chatTuDo() {
        return agentService.chatTuDo();
    }

    /** Mở hội thoại đang mở gần nhất (chưa có thì tạo) kèm 50 tin gần nhất và hồ sơ đang chọn. */
    @PostMapping
    public TroLyDto.HoiThoai mo(@RequestParam(required = false) Long hoSoId) {
        return agentService.mo(hoSoId);
    }

    /** Gửi một tin, nhận câu trả lời kèm thẻ. Mô hình chạy CPU: tối đa 45 giây, quá thì chế độ luật. */
    @PostMapping("/{id}/tin-nhan")
    public TroLyDto.TraLoi gui(@PathVariable long id, @Valid @RequestBody TroLyDto.GuiTinNhan body) {
        return agentService.gui(id, body.noiDung(), body.hoSoId(), body.goiY());
    }

    /** Chọn hồ sơ cho phiên (thẻ CHON_HO_SO) — lưu vào memory của hội thoại. */
    @PutMapping("/{id}/ho-so")
    public ResponseEntity<Void> chonHoSo(@PathVariable long id, @Valid @RequestBody TroLyDto.ChonHoSo body) {
        agentService.chonHoSo(id, body.hoSoId());
        return ResponseEntity.noContent().build();
    }

    /** Đóng hội thoại → DA_DONG; lần mở sau tạo hội thoại mới. */
    @PostMapping("/{id}/dong")
    public ResponseEntity<Void> dong(@PathVariable long id) {
        agentService.dong(id);
        return ResponseEntity.noContent().build();
    }
}
