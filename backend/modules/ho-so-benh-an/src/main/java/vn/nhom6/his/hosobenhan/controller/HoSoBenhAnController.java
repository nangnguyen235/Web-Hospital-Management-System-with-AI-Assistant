package vn.nhom6.his.hosobenhan.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.RestController;
import vn.nhom6.his.hosobenhan.constant.TrangThaiBenhAn;
import vn.nhom6.his.hosobenhan.dto.BenhAnDto;
import vn.nhom6.his.hosobenhan.services.KhamService;

/**
 * Bác sĩ khám bệnh (FR-BS-03…05, 07…10). Cùng route gốc với {@link TiepNhanController},
 * {@link XetNghiemController}, {@link BenhAnCuaToiController}, {@link NhacThuocController} — tách theo vai trò.
 */
@RestController
@RequestMapping("/api/ho-so-benh-an")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BAC_SI')")
public class HoSoBenhAnController {

    private final KhamService khamService;

    @GetMapping("/lich/{lichKhamId}")
    public List<BenhAnDto.BenhAnGon> benhAnCuaLich(@PathVariable long lichKhamId,
                                                   @RequestParam(required = false) TrangThaiBenhAn trangThai) {
        return khamService.cuaLich(lichKhamId, trangThai);
    }

    @GetMapping("/benh-an/{id}")
    public BenhAnDto.ChiTiet chiTietBacSi(@PathVariable long id) {
        return khamService.chiTiet(id);
    }

    @PostMapping("/benh-an/{id}/nhan-kham")
    public BenhAnDto.ChiTiet nhanKham(@PathVariable long id) {
        return khamService.nhanKham(id);
    }

    @PutMapping("/benh-an/{id}")
    public BenhAnDto.ChiTiet ghi(@PathVariable long id, @Valid @RequestBody BenhAnDto.GhiBenhAn r) {
        return khamService.ghi(id, r);
    }

    @PostMapping("/benh-an/{id}/hoan-tat")
    public BenhAnDto.ChiTiet hoanTat(@PathVariable long id) {
        return khamService.hoanTat(id);
    }

    @GetMapping("/benh-an/{id}/lich-su")
    public List<BenhAnDto.LichSu> lichSuTrongKhoa(@PathVariable long id) {
        return khamService.lichSu(id);
    }

    @PostMapping("/benh-an/{id}/xet-nghiem")
    public BenhAnDto.XetNghiem chiDinh(@PathVariable long id, @Valid @RequestBody BenhAnDto.ChiDinh r) {
        return khamService.chiDinh(id, r);
    }

    @PostMapping("/benh-an/{id}/xet-nghiem/nhieu")
    public List<BenhAnDto.XetNghiem> chiDinhNhieu(@PathVariable long id, @Valid @RequestBody BenhAnDto.ChiDinhNhieu r) {
        return khamService.chiDinhNhieu(id, r);
    }

    @DeleteMapping("/xet-nghiem/{id}")
    public ResponseEntity<Void> xoaXetNghiem(@PathVariable long id) {
        khamService.xoaXetNghiem(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/benh-an/{id}/thuoc")
    public BenhAnDto.KetQuaKeThuoc keThuoc(@PathVariable long id, @Valid @RequestBody BenhAnDto.KeThuoc r) {
        return khamService.keThuoc(id, r);
    }

    @DeleteMapping("/thuoc/{chiTietId}")
    public BenhAnDto.DonThuoc xoaThuoc(@PathVariable long chiTietId) {
        return khamService.xoaThuoc(chiTietId);
    }
}
