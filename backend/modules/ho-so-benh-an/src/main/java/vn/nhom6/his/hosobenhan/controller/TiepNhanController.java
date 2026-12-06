package vn.nhom6.his.hosobenhan.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.hosobenhan.dto.BenhAnDto;
import vn.nhom6.his.hosobenhan.services.TiepNhanService;

/** Điều dưỡng tiếp nhận khách đặt trước (FR-DD-03…05, BR-13). */
@RestController
@RequestMapping("/api/ho-so-benh-an")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DIEU_DUONG')")
public class TiepNhanController {

    private final TiepNhanService tiepNhanService;

    @GetMapping("/tiep-nhan/kiem-tra")
    public BenhAnDto.PhieuTiepNhan kiemTraPhieu(@RequestParam String maPhieu, @RequestParam int phongId) {
        return tiepNhanService.kiemTra(maPhieu, phongId);
    }

    @PostMapping("/tiep-nhan")
    public BenhAnDto.KetQuaTiepNhan tiepNhan(@Valid @RequestBody BenhAnDto.TiepNhan r) {
        return tiepNhanService.tiepNhan(r);
    }
}
