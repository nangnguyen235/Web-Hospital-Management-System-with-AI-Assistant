package vn.nhom6.his.hosobenhan.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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
import vn.nhom6.his.hosobenhan.dto.BenhAnDto;
import vn.nhom6.his.hosobenhan.services.NhacThuocService;

/** Bệnh nhân bật, sửa, xóa nhắc uống thuốc và xác nhận từng lần nhắc (FR-BN-15, BR-21). */
@RestController
@RequestMapping("/api/ho-so-benh-an")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BENH_NHAN')")
public class NhacThuocController {

    private final NhacThuocService nhacThuocService;

    @GetMapping("/nhac-thuoc")
    public List<BenhAnDto.NhacThuoc> nhacThuoc(@RequestParam long hoSoId) {
        return nhacThuocService.cuaHoSo(hoSoId);
    }

    @PostMapping("/nhac-thuoc")
    public BenhAnDto.NhacThuoc taoNhacThuoc(@Valid @RequestBody BenhAnDto.TaoNhacThuoc r) {
        return nhacThuocService.tao(r);
    }

    @PutMapping("/nhac-thuoc/{id}")
    public BenhAnDto.NhacThuoc suaNhacThuoc(@PathVariable long id, @Valid @RequestBody BenhAnDto.TaoNhacThuoc r) {
        return nhacThuocService.sua(id, r);
    }

    @DeleteMapping("/nhac-thuoc/{id}")
    public ResponseEntity<Void> xoaNhacThuoc(@PathVariable long id) {
        nhacThuocService.xoa(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/nhac-thuoc/theo-ngay")
    public List<BenhAnDto.LanNhac> theoNgay(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay) {
        return nhacThuocService.theoNgay(ngay);
    }

    @GetMapping("/nhac-thuoc/den-gio")
    public List<BenhAnDto.LanNhac> denGio() {
        return nhacThuocService.denGio();
    }

    @PostMapping("/nhac-thuoc/lan/{chiTietId}/{hanhDong}")
    public BenhAnDto.LanNhac xacNhan(@PathVariable long chiTietId, @PathVariable BenhAnDto.HanhDongNhac hanhDong) {
        return nhacThuocService.xacNhan(chiTietId, hanhDong);
    }
}
