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
import vn.nhom6.his.nguoidung.dto.QuanTriDto;
import vn.nhom6.his.nguoidung.services.QuanTriNguoiDungService;
import vn.nhom6.his.shared.kernel.PageResponse;

/** Admin quản lý tài khoản: tìm, xem, xóa/khôi phục (FR-AD-02). */
@RestController
@RequestMapping("/api/nguoi-dung")
@RequiredArgsConstructor
@PreAuthorize("hasRole('QUAN_TRI')")
public class AdminTaiKhoanController {

    private final QuanTriNguoiDungService quanTriService;

    @GetMapping("/admin/tai-khoan")
    public PageResponse<QuanTriDto.TaiKhoan> timTaiKhoan(@RequestParam(required = false) String tuKhoa,
                                                         @RequestParam(required = false) String loai,
                                                         @RequestParam(required = false) Boolean daXoa,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int pageSize) {
        return quanTriService.timTaiKhoan(tuKhoa, loai, daXoa, page, pageSize);
    }

    @GetMapping("/admin/tai-khoan/{id}")
    public QuanTriDto.TaiKhoanChiTiet taiKhoan(@PathVariable long id) {
        return quanTriService.chiTietTaiKhoan(id);
    }

    @DeleteMapping("/admin/tai-khoan/{id}")
    public ResponseEntity<Void> xoaTaiKhoan(@PathVariable long id) {
        quanTriService.doiTrangThaiTaiKhoan(id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/admin/tai-khoan/{id}/khoi-phuc")
    public ResponseEntity<Void> khoiPhucTaiKhoan(@PathVariable long id) {
        quanTriService.doiTrangThaiTaiKhoan(id, false);
        return ResponseEntity.noContent().build();
    }
}
