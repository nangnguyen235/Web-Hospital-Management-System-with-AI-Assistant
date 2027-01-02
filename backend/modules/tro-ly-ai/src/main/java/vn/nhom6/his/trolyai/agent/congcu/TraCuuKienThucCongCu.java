package vn.nhom6.his.trolyai.agent.congcu;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.shared.kernel.util.VanBan;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.hangrao.HuongDanTheHos;
import vn.nhom6.his.trolyai.rag.services.KienThucClient;
import vn.nhom6.his.trolyai.rag.services.KienThucClient.DoanKienThuc;

/** {@code tra_cuu_kien_thuc}: RAG — 3 đoạn tài liệu trong phạm vi vai trò được phép (bệnh nhân: CONG_KHAI). */
@Component
@RequiredArgsConstructor
class TraCuuKienThucCongCu implements CongCu {

    private final KienThucClient kienThuc;

    @Override
    public String ten() {
        return "tra_cuu_kien_thuc";
    }

    @Override
    public KetQuaCongCu chay(ThamSo thamSo, NguCanhCongCu nc) {
        // Câu gửi ai-model cũng phải che SĐT, CCCD, email như prompt (BR-23, rule 3) — câu gốc của bệnh nhân chưa được che.
        String cau = VanBan.anThongTinCaNhan(thamSo.chuoi("cau_hoi", 300).orElse(nc.cauHoi()));
        List<DoanKienThuc> doan = kienThuc.tim(cau, nc.phamVi(), 3, nc.conLai());
        if (doan.isEmpty()) {
            return new KetQuaCongCu("Không có tài liệu phù hợp. Nói chưa có thông tin, mời bệnh nhân hỏi quầy tiếp đón hoặc đi khám.",
                    List.of(), null, true);
        }
        // Luôn xét câu gốc, tránh dùng câu do LLM viết lại để bỏ qua bước lọc tư vấn.
        var huongDan = HuongDanTheHos.tim(nc.cauHoi());
        if (huongDan.isPresent()) {
            for (DoanKienThuc d : doan) {
                var trich = huongDan.get().trich(d);
                if (trich.isPresent()) {
                    String nd = trich.get();
                    return KetQuaCongCu.ketThuc(nd, theNguon(List.of(d)), nd);
                }
            }
        }
        String noiDung = doan.stream().map(d -> "[" + d.tieuDe() + "] " + d.noiDung()).collect(Collectors.joining("\n\n"));
        return new KetQuaCongCu(noiDung, List.of(theNguon(doan)), null, true);
    }

    private static TroLyDto.The theNguon(List<DoanKienThuc> doan) {
        List<Map<String, String>> nguon = doan.stream().map(d -> Map.of("taiLieu", d.taiLieu(), "tieuDe", d.tieuDe()))
                .distinct().toList();
        return new TroLyDto.The("NGUON", Map.of("nguon", nguon));
    }
}
