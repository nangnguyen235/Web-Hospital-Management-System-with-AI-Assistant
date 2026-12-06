package vn.nhom6.his.hosobenhan.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.hosobenhan.dto.BenhAnDto;
import vn.nhom6.his.hosobenhan.services.BenhNhanKhamService;

/** Bệnh nhân xem lịch sử khám, bệnh án của hồ sơ mình và đánh giá bác sĩ (FR-BN-11, 14). */
@RestController
@RequestMapping("/api/ho-so-benh-an")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BENH_NHAN')")
public class BenhAnCuaToiController {

    private final BenhNhanKhamService benhNhanKhamService;

    @GetMapping("/lich-su")
    public List<BenhAnDto.LichSu> lichSu(@RequestParam long hoSoId) {
        return benhNhanKhamService.lichSu(hoSoId);
    }

    @GetMapping("/cua-toi/{benhAnId}")
    public BenhAnDto.ChiTiet benhAnCuaToi(@PathVariable long benhAnId) {
        return benhNhanKhamService.chiTiet(benhAnId);
    }

    @PostMapping("/cua-toi/{benhAnId}/danh-gia")
    public ResponseEntity<Void> danhGia(@PathVariable long benhAnId, @Valid @RequestBody BenhAnDto.DanhGia r) {
        benhNhanKhamService.danhGia(benhAnId, r);
        return ResponseEntity.noContent().build();
    }
}
