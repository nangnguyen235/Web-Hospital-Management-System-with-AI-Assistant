package vn.nhom6.his.trolyai.agent.hangrao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.shared.kernel.util.VanBan;
import vn.nhom6.his.trolyai.agent.congcu.BoCongCu;
import vn.nhom6.his.trolyai.agent.congcu.NguCanhCongCu;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.dto.GoiYChat;
import vn.nhom6.his.trolyai.agent.services.GoiYKhoaService;
import vn.nhom6.his.trolyai.agent.services.HoiThoaiService.NhatKyCongCu;
import vn.nhom6.his.trolyai.agent.services.KetQuaAgent;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;

/**
 * Chế độ luật (BR-23) khi ai-model lỗi hoặc quá giờ — KHÔNG dùng API AI bên ngoài: từ khóa ý định ({@code y_dinh} trong
 * {@code luat.json}) + gợi ý khoa theo luật → backend tự chạy công cụ, trả câu mẫu kèm thẻ. Không gọi công cụ tra tài liệu
 * (cần ai-model).
 */
@Component
@RequiredArgsConstructor
public class CheDoLuat {

    static final String TRA_LOI_KHI_BAN = "Trợ lý AI đang tạm bận nên chưa trả lời chi tiết được. Bạn có thể hỏi về đơn thuốc, "
            + "phiếu khám, nhắc uống thuốc, lịch tái khám hoặc tìm lịch khám theo khoa; hoặc xem trang Tìm bác sĩ.";
    private static final Pattern XEM_THONG_TIN = Pattern.compile(
            "(?:cho (?:toi|minh|em) )?(?:xem|mo|hien thi|tra cuu) "
                    + "(don thuoc|toa thuoc|phieu kham|lich su kham|lich nhac thuoc|lich nhac uong thuoc|nhac thuoc)"
                    + "(?: (?:gan nhat|cua (?:toi|minh|em))){0,2}");
    private static final Pattern HOI_LICH = Pattern.compile(
            "khoa @khoa (?:hom nay |ngay mai |tuan nay |tuan sau |tuan toi )?"
                    + "(?:con lich(?: kham)?|con cho)"
                    + "(?: (?:hom nay|ngay mai|tuan nay|tuan sau|tuan toi))?"
                    + "(?: (?:buoi )?(sang|chieu))?(?: khong)?");

    private final BoCongCu boCongCu;
    private final GoiYKhoaService goiYKhoa;

    private static final Pattern TIM_LICH = Pattern.compile("(?:toi muon |minh muon )?(?:tim|xem) lich kham");

    private static String chuanHoa(String cau) {
        return VanBan.boDau(VanBan.thuong(cau)).replaceFirst("[?.!]+$", "").strip();
    }

    private static Optional<KetQuaAgent> dap(String cau, List<TroLyDto.The> the) {
        return Optional.of(new KetQuaAgent(cau, the, List.of(), NguonTraLoi.QUY_TAC, false, false));
    }

    public KetQuaAgent traLoiNut(GoiYChat nut, NguCanhCongCu nc, boolean chatTuDo) {
        List<TroLyDto.The> the = new ArrayList<>();
        List<NhatKyCongCu> nhatKy = new ArrayList<>();
        String cau = switch (nut) {
            case TIM_LICH -> {
                if (nc.dsKhoa().isEmpty()) yield "Hiện chưa có chuyên khoa để tra lịch.";
                the.add(theChonKhoa(nc));
                yield "Bạn muốn tìm lịch khám của khoa nào?";
            }
            case LICH_THEO_KHOA -> {
                var khoa = nc.dsKhoa().stream().filter(k -> nc.cauHoi().equals("Khoa " + k.tenKhoa() + " còn lịch khám không?")).findFirst().orElseThrow();
                yield chay("tim_lich_kham", Map.of("khoa_id", khoa.id()), nc, the, nhatKy);
            }
            case LICH_CUA_TOI, XEM_VE, THANH_TOAN -> {
                String muc = switch (nut) {
                    case LICH_CUA_TOI -> "LICH_SAP_TOI";
                    case THANH_TOAN -> "THANH_TOAN_KHAM";
                    default -> "PHIEU_KHAM";
                };
                yield chay("xem_thong_tin_cua_toi", Map.of("muc", muc), nc, the, nhatKy);
            }
            case DOI_LICH -> "TheHos chưa hỗ trợ đổi giờ trực tuyến cho phiếu đã đặt. Bạn có thể xem lại giờ khám trong mục Xem vé và liên hệ quầy tiếp nhận để được hướng dẫn.";
            case HUY_LICH -> "Phiếu khám đã thanh toán không thể hủy hoặc hoàn tiền. Với lượt đang chờ thanh toán, hệ thống tự nhả chỗ khi hết thời hạn giữ chỗ 15 phút.";
            case GOI_Y_KHOA -> {
                the.add(new TroLyDto.The("DANH_MUC_KHOA", Map.of()));
                yield chatTuDo ? "Bạn có thể mô tả triệu chứng hoặc xem phạm vi khám của từng chuyên khoa bên dưới."
                        : "Bạn có thể xem phạm vi khám của từng chuyên khoa và chọn bác sĩ bên dưới.";
            }
        };
        return new KetQuaAgent(cau, the, nhatKy, NguonTraLoi.QUY_TAC, false, false);
    }

    private static TroLyDto.The theChonKhoa(NguCanhCongCu nc) {
        return new TroLyDto.The("CHON_KHOA_LICH", Map.of("tenKhoa", nc.dsKhoa().stream().map(KhoaTroLy::tenKhoa).toList()));
    }

    /** Chỉ đi thẳng khi toàn câu khớp một yêu cầu đọc dữ liệu đơn giản. */
    public Optional<KetQuaAgent> traLoiTrucTiep(NguCanhCongCu nc) {
        String cau = chuanHoa(nc.cauHoi());
        if (cau.matches("(?:xin chao|chao ban|chao tro ly|hello|hi)")) {
            return dap("Chào bạn! Bạn muốn tìm lịch khám, xem phiếu khám hay tra cứu đơn thuốc của mình?", List.of());
        }
        if (TIM_LICH.matcher(cau).matches() && !nc.dsKhoa().isEmpty()) {
            return dap("Bạn muốn tìm lịch khám của khoa nào?", List.of(theChonKhoa(nc)));
        }
        if (nc.cauTruoc() != null && TIM_LICH.matcher(chuanHoa(nc.cauTruoc())).matches()) {
            for (KhoaTroLy khoa : nc.dsKhoa()) {
                String ten = chuanHoa(khoa.tenKhoa());
                if (cau.equals(ten) || cau.equals("khoa " + ten)) {
                    return traLoiTrucTiep("tim_lich_kham", Map.of("khoa_id", khoa.id()), nc);
                }
            }
        }
        if (HuongDanTheHos.tim(nc.cauHoi()).isPresent()) {
            return traLoiTrucTiep("tra_cuu_kien_thuc", Map.of("cau_hoi", nc.cauHoi()), nc);
        }
        var xem = XEM_THONG_TIN.matcher(cau);
        if (xem.matches()) {
            String muc = switch (xem.group(1)) {
                case "don thuoc", "toa thuoc" -> "DON_THUOC";
                case "phieu kham" -> "PHIEU_KHAM";
                case "lich su kham" -> "LICH_SU_KHAM";
                default -> "NHAC_THUOC";
            };
            return traLoiTrucTiep("xem_thong_tin_cua_toi", Map.of("muc", muc), nc);
        }
        if (cau.matches("(?:cho (?:toi|minh|em) )?xem theo doi suc khoe(?: cua (?:toi|minh|em))?")) {
            return traLoiTrucTiep("theo_doi_suc_khoe", Map.of(), nc);
        }
        if (!cau.startsWith("khoa ")) {
            return Optional.empty();
        }
        for (KhoaTroLy khoa : nc.dsKhoa()) {
            String ten = VanBan.boDau(VanBan.thuong(khoa.tenKhoa()));
            String cauTheoKhoa = cau.replaceFirst("(?<=khoa )" + Pattern.quote(ten) + "(?= )", "@khoa");
            var lich = HOI_LICH.matcher(cauTheoKhoa);
            if (lich.matches() && !cauTheoKhoa.equals(cau)) {
                String buoi = lich.group(1);
                return traLoiTrucTiep("tim_lich_kham", buoi == null ? Map.of("khoa_id", khoa.id())
                        : Map.of("khoa_id", khoa.id(), "buoi", "sang".equals(buoi) ? "SANG" : "CHIEU"), nc);
            }
        }
        return Optional.empty();
    }

    private Optional<KetQuaAgent> traLoiTrucTiep(String ten, Map<String, Object> thamSo, NguCanhCongCu nc) {
        BoCongCu.ThucThi tt = boCongCu.chay(ten, thamSo, nc);
        return tt.ketQua().coCauMau()
                ? Optional.of(new KetQuaAgent(tt.ketQua().cauMau(), tt.ketQua().the(), List.of(tt.nhatKy()),
                        NguonTraLoi.QUY_TAC, false, false))
                : Optional.empty();
    }

    public KetQuaAgent traLoi(NguCanhCongCu nc) {
        String yDinh = yDinh(nc.cauHoi());
        List<TroLyDto.The> the = new ArrayList<>();
        List<NhatKyCongCu> nhatKy = new ArrayList<>();
        String cau = switch (yDinh == null ? "" : yDinh) {
            case "DON_THUOC", "NHAC_THUOC", "PHIEU_KHAM", "LICH_SU_KHAM" ->
                    chay("xem_thong_tin_cua_toi", Map.of("muc", yDinh), nc, the, nhatKy);
            case "THEO_DOI" -> chay("theo_doi_suc_khoe", Map.of(), nc, the, nhatKy);
            default -> {
                Optional<KhoaTroLy> khoa = khoaTheoTen(nc).or(() -> goiYKhoa.goiY(nc.dsKhoa(), nc.cauHoi(), nc.cauTruoc()));
                Integer khoaId = khoa.map(KhoaTroLy::id).orElse("TIM_LICH".equals(yDinh) ? nc.phien().khoaId() : null);
                if (khoaId == null) {
                    yield TRA_LOI_KHI_BAN;
                }
                String mo = khoa.map(k -> "Với mô tả của bạn, bạn có thể khám khoa " + k.tenKhoa() + ". ").orElse("");
                yield mo + chay("tim_lich_kham", Map.of("khoa_id", khoaId), nc, the, nhatKy);
            }
        };
        return new KetQuaAgent(cau, the, nhatKy, NguonTraLoi.CHE_DO_LUAT, false, false);
    }

    private String chay(String ten, Map<String, Object> thamSo, NguCanhCongCu nc, List<TroLyDto.The> the,
                        List<NhatKyCongCu> nhatKy) {
        BoCongCu.ThucThi tt = boCongCu.chay(ten, thamSo, nc);
        nhatKy.add(tt.nhatKy());
        the.addAll(tt.ketQua().the());
        return tt.ketQua().coCauMau() ? tt.ketQua().cauMau() : TRA_LOI_KHI_BAN;
    }

    /** Ý định đầu tiên (theo thứ tự trong luat.json) có cụm từ xuất hiện trong câu. */
    static String yDinh(String cau) {
        String t = VanBan.thuong(cau);
        String k = VanBan.boDau(t);
        for (var e : LuatTroLy.LUAT.yDinh().entrySet()) {
            if (e.getValue().stream().anyMatch(c -> VanBan.chuaCum(t, c) || VanBan.chuaCum(k, c))) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Câu nhắc thẳng tên khoa ("khoa Nhi còn lịch không?"). */
    private static Optional<KhoaTroLy> khoaTheoTen(NguCanhCongCu nc) {
        String t = VanBan.thuong(nc.cauHoi());
        return nc.dsKhoa().stream().filter(k -> VanBan.chuaCum(t, VanBan.thuong(k.tenKhoa()))).findFirst();
    }
}
