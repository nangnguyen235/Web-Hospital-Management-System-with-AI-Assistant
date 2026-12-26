package vn.nhom6.his.hosobenhan.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.nhom6.his.hosobenhan.constant.TrangThaiXetNghiem;
import vn.nhom6.his.hosobenhan.dto.BenhAnDto;
import vn.nhom6.his.hosobenhan.services.XetNghiemService;

/**
 * Xét nghiệm: phòng xét nghiệm của điều dưỡng (FR-DD-09…11), tra mã + thanh toán + kết quả (FR-BN-12, 13; quầy).
 * Bác sĩ chỉ định, xóa xét nghiệm ở {@link HoSoBenhAnController}.
 */
@RestController
@RequestMapping("/api/ho-so-benh-an")
@RequiredArgsConstructor
public class XetNghiemController {

    private static final String DIEU_DUONG = "hasRole('DIEU_DUONG')";

    private final XetNghiemService xetNghiemService;

    @Value("${his.frontend-url:https://nangnguyen.me}")
    private String frontendUrl;

    @GetMapping("/xet-nghiem/phong/{phongId}")
    @PreAuthorize(DIEU_DUONG)
    public List<BenhAnDto.XetNghiem> xetNghiemCuaPhong(@PathVariable int phongId,
                                                       @RequestParam(required = false) TrangThaiXetNghiem trangThai) {
        return xetNghiemService.homNayCuaPhong(phongId, trangThai);
    }

    @GetMapping("/xet-nghiem/phong/{phongId}/so")
    @PreAuthorize("permitAll()")
    public BenhAnDto.SoPhongXetNghiem soPhong(@PathVariable int phongId) {
        return xetNghiemService.soCuaPhong(phongId);
    }

    @PostMapping("/xet-nghiem/phong/{phongId}/goi-tiep")
    @PreAuthorize(DIEU_DUONG)
    public BenhAnDto.SoPhongXetNghiem goiTiepXetNghiem(@PathVariable int phongId) {
        return xetNghiemService.goiTiep(phongId);
    }

    @PostMapping("/xet-nghiem/{id}/nhan")
    @PreAuthorize(DIEU_DUONG)
    public BenhAnDto.XetNghiem nhanXetNghiem(@PathVariable long id) {
        return xetNghiemService.nhan(id);
    }

    @PostMapping(value = "/xet-nghiem/{id}/hoan-tat", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(DIEU_DUONG)
    public BenhAnDto.XetNghiem hoanTatXetNghiem(@PathVariable long id,
                                                @RequestParam(value = "ketQua", required = false) String ketQua,
                                                @RequestPart(value = "file", required = false) MultipartFile file) {
        return xetNghiemService.hoanTat(id, ketQua, file);
    }

    @GetMapping("/xet-nghiem/ma/{ma}")
    @PreAuthorize("hasAnyRole('BENH_NHAN','DIEU_DUONG')")
    public BenhAnDto.XetNghiem traMa(@PathVariable String ma) {
        return xetNghiemService.traMa(ma);
    }

    @PostMapping("/xet-nghiem/ma/{ma}/thanh-toan")
    @PreAuthorize("hasAnyRole('BENH_NHAN','DIEU_DUONG')")
    public BenhAnDto.ThanhToan thanhToan(@PathVariable String ma, HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        return xetNghiemService.thanhToan(ma, origin == null || origin.isBlank() ? frontendUrl : origin, request.getRemoteAddr());
    }

    @GetMapping("/xet-nghiem/{id}/ket-qua")
    @PreAuthorize("hasAnyRole('BENH_NHAN','BAC_SI','DIEU_DUONG')")
    public String urlKetQua(@PathVariable long id) {
        return xetNghiemService.urlKetQua(id);
    }
}
