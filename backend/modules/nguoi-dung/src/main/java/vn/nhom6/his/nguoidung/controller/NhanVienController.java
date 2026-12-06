package vn.nhom6.his.nguoidung.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.nguoidung.constant.HocHam;
import vn.nhom6.his.nguoidung.constant.LoaiNhanVien;
import vn.nhom6.his.nguoidung.dto.NhanVienDto;
import vn.nhom6.his.nguoidung.services.NhanVienService;
import vn.nhom6.his.shared.kernel.CongKhai;
import vn.nhom6.his.shared.kernel.PageResponse;

/** Bác sĩ công khai (FR-BN-07); nhân viên khoa mình (trưởng khoa, điều dưỡng trưởng). Phần Admin ở {@link AdminNhanVienController}, {@link AdminTaiKhoanController}, {@link AdminBenhNhanController}. */
@RestController
@RequestMapping("/api/nguoi-dung")
@RequiredArgsConstructor
public class NhanVienController {

    private final NhanVienService nhanVienService;

    // ---- Công khai ----
    @GetMapping("/bac-si")
    @CongKhai
    public PageResponse<NhanVienDto.BacSiCongKhai> timBacSi(@RequestParam(required = false) String tuKhoa,
                                                            @RequestParam(required = false) Integer khoaId,
                                                            @RequestParam(required = false) HocHam hocHam,
                                                            @RequestParam(defaultValue = "1") int page,
                                                            @RequestParam(defaultValue = "20") int pageSize) {
        return nhanVienService.timBacSi(tuKhoa, khoaId, hocHam, page, pageSize);
    }

    @GetMapping("/bac-si/{id}")
    @CongKhai
    public NhanVienDto.BacSiCongKhai bacSi(@PathVariable long id) {
        return nhanVienService.bacSi(id);
    }

    // ---- Trưởng khoa / điều dưỡng trưởng ----
    @GetMapping("/nhan-vien/khoa-toi")
    @PreAuthorize("hasAuthority('TRUONG_KHOA')")
    public List<NhanVienDto.Gon> nhanVienKhoaToi(@RequestParam LoaiNhanVien loai) {
        return nhanVienService.nhanVienKhoaToi(loai);
    }
}
