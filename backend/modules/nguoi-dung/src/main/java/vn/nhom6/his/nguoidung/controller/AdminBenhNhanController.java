package vn.nhom6.his.nguoidung.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.nguoidung.dto.HoSoDto;
import vn.nhom6.his.nguoidung.dto.QuanTriDto;
import vn.nhom6.his.nguoidung.services.QuanTriNguoiDungService;
import vn.nhom6.his.shared.kernel.PageResponse;

/** Admin xem bệnh nhân, hồ sơ; xóa/khôi phục hồ sơ (FR-AD-08). */
@RestController
@RequestMapping("/api/nguoi-dung")
@RequiredArgsConstructor
@PreAuthorize("hasRole('QUAN_TRI')")
public class AdminBenhNhanController {

    private final QuanTriNguoiDungService quanTriService;

    @GetMapping("/admin/benh-nhan")
    public PageResponse<QuanTriDto.BenhNhan> timBenhNhan(@RequestParam(required = false) String tuKhoa,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int pageSize) {
        return quanTriService.timBenhNhan(tuKhoa, page, pageSize);
    }

    @GetMapping("/admin/benh-nhan/{id}")
    public QuanTriDto.BenhNhanChiTiet benhNhan(@PathVariable long id) {
        return quanTriService.chiTietBenhNhan(id);
    }

    @GetMapping("/admin/ho-so")
    public PageResponse<HoSoDto> timHoSo(@RequestParam(required = false) String tuKhoa,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int pageSize) {
        return quanTriService.timHoSo(tuKhoa, page, pageSize);
    }

    @DeleteMapping("/admin/ho-so/{id}")
    public ResponseEntity<Void> xoaHoSo(@PathVariable long id) {
        quanTriService.doiTrangThaiHoSo(id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/admin/ho-so/{id}/khoi-phuc")
    public ResponseEntity<Void> khoiPhucHoSo(@PathVariable long id) {
        quanTriService.doiTrangThaiHoSo(id, false);
        return ResponseEntity.noContent().build();
    }
}
