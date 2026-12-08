package vn.nhom6.his.trolyai.agent.congcu;

import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.services.GoiYKhoaService;

/** {@code goi_y_khoa}: khoa do LUẬT backend chọn ({@code dm_khoa.tu_khoa_trieu_chung}) — mô hình không tự chọn khoa. */
@Component
@RequiredArgsConstructor
class GoiYKhoaCongCu implements CongCu {

    /** = CHUA_XAC_DINH trong ai/huan-luyen/sinh_du_lieu.py (kết quả công cụ lúc train phải giống lúc chạy). */
    static final String CHUA_XAC_DINH = "Khoa gợi ý: Chưa xác định. Không tự nêu khoa; hỏi thêm triệu chứng (vị trí, thời gian, mức độ).";

    private final GoiYKhoaService goiYKhoa;

    @Override
    public String ten() {
        return "goi_y_khoa";
    }

    @Override
    public KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc) {
        String trieuChung = thamSo.chuoi("trieu_chung", 500).orElse(nc.cauHoi());
        Optional<KhoaTroLy> khoa = goiYKhoa.goiY(nc.dsKhoa(), trieuChung, nc.cauTruoc());
        if (khoa.isEmpty()) {
            khoa = goiYKhoa.goiY(nc.dsKhoa(), nc.cauHoi(), nc.cauTruoc());
        }
        if (khoa.isEmpty()) {
            return KetQuaCongCu.choMoHinh(CHUA_XAC_DINH);
        }
        KhoaTroLy k = khoa.get();
        nc.capNhatPhien(nc.phien().voiKhoa(k.id()));
        return new KetQuaCongCu("Khoa gợi ý: " + k.id() + ": " + k.tenKhoa()
                + ". Nêu đúng khoa này, không chẩn đoán; có thể tìm lịch bằng tim_lich_kham với khoa_id=" + k.id() + ".",
                java.util.List.of(new TroLyDto.The("GOI_Y_KHOA", Map.of("khoaId", k.id(), "tenKhoa", k.tenKhoa()))), null, false);
    }
}
