package vn.nhom6.his.nguoidung.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.nhom6.his.nguoidung.constant.LoaiNhanVien;
import vn.nhom6.his.nguoidung.dto.NhanVienDto;
import vn.nhom6.his.nguoidung.services.NhanVienService;
import vn.nhom6.his.shared.kernel.PageResponse;

/** Admin quản lý nhân viên: tìm, tạo, sửa, đổi khoa, trưởng khoa, ảnh, xóa/khôi phục (FR-AD-03, 04). */
@RestController
@RequestMapping("/api/nguoi-dung")
@RequiredArgsConstructor
@PreAuthorize("hasRole('QUAN_TRI')")
public class AdminNhanVienController {

    private final NhanVienService nhanVienService;

    @GetMapping("/admin/nhan-vien")
    public PageResponse<NhanVienDto> timNhanVien(@RequestParam(required = false) String tuKhoa,
                                                 @RequestParam(required = false) LoaiNhanVien loai,
                                                 @RequestParam(required = false) Integer khoaId,
                                                 @RequestParam(required = false) Boolean daXoa,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int pageSize) {
        return nhanVienService.timKiem(tuKhoa, loai, khoaId, daXoa, page, pageSize);
    }

    @GetMapping("/admin/nhan-vien/{id}")
    public NhanVienDto nhanVien(@PathVariable long id) {
        return nhanVienService.chiTiet(id);
    }

    @PostMapping("/admin/nhan-vien")
    public NhanVienDto taoNhanVien(@Valid @RequestBody NhanVienDto.Luu r) {
        return nhanVienService.tao(r);
    }

    @PutMapping("/admin/nhan-vien/{id}")
    public NhanVienDto suaNhanVien(@PathVariable long id, @Valid @RequestBody NhanVienDto.Luu r) {
        return nhanVienService.capNhat(id, r);
    }

    @PutMapping("/admin/nhan-vien/{id}/khoa")
    public NhanVienDto doiKhoa(@PathVariable long id, @RequestBody NhanVienDto.DoiKhoa r) {
        return nhanVienService.doiKhoa(id, r.khoaId());
    }

    @PostMapping("/admin/nhan-vien/{id}/truong-khoa")
    public NhanVienDto datTruongKhoa(@PathVariable long id) {
        return nhanVienService.datTruongKhoa(id, true);
    }

    @DeleteMapping("/admin/nhan-vien/{id}/truong-khoa")
    public NhanVienDto boTruongKhoa(@PathVariable long id) {
        return nhanVienService.datTruongKhoa(id, false);
    }

    @PutMapping(value = "/admin/nhan-vien/{id}/anh-dai-dien", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String anhNhanVien(@PathVariable long id, @RequestPart("file") MultipartFile file) {
        return nhanVienService.capNhatAnh(id, file);
    }

    @DeleteMapping("/admin/nhan-vien/{id}")
    public ResponseEntity<Void> xoaNhanVien(@PathVariable long id) {
        nhanVienService.doiTrangThai(id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/admin/nhan-vien/{id}/khoi-phuc")
    public ResponseEntity<Void> khoiPhucNhanVien(@PathVariable long id) {
        nhanVienService.doiTrangThai(id, false);
        return ResponseEntity.noContent().build();
    }
}
