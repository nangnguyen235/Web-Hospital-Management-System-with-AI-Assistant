package vn.nhom6.his.trolyai.agent.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.contracts.nguoidung.NguoiDungContracts;
import vn.nhom6.his.shared.kernel.CurrentUser;
import vn.nhom6.his.shared.kernel.Loi;
import vn.nhom6.his.shared.kernel.util.VanBan;
import vn.nhom6.his.trolyai.agent.congcu.BoCongCu;
import vn.nhom6.his.trolyai.agent.congcu.NguCanhCongCu;
import vn.nhom6.his.trolyai.agent.dto.TroLyDto;
import vn.nhom6.his.trolyai.agent.dto.GoiYChat;
import vn.nhom6.his.trolyai.agent.hangrao.CheDoLuat;
import vn.nhom6.his.trolyai.agent.hangrao.HangRaoVao;
import vn.nhom6.his.trolyai.agent.hangrao.LocDauRa;
import vn.nhom6.his.trolyai.agent.hangrao.NhanDienCapCuu;
import vn.nhom6.his.trolyai.agent.services.HoiThoaiService.NhatKyCongCu;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;
import vn.nhom6.his.trolyai.chung.constant.NguonTraLoi;
import vn.nhom6.his.trolyai.chung.services.GoiCongCu;
import vn.nhom6.his.trolyai.chung.services.LoiMoHinh;
import vn.nhom6.his.trolyai.chung.services.MoHinhChuanOpenAi;
import vn.nhom6.his.trolyai.chung.services.TinNhanMoHinh;
import vn.nhom6.his.trolyai.rag.constant.PhamVi;

/**
 * Trợ lý sức khỏe một agent (FR-BN-17, BR-23). Mỗi tin: guardrail vào → luật cấp cứu → vòng agent (mô hình đề xuất gọi
 * công cụ, backend kiểm và chạy, tối đa {@code soVongToiDa} lượt, tổng ≤ {@code tongGiayCho} giây) → guardrail ra → lưu.
 * ai-model lỗi/quá giờ → chế độ luật. LLM KHÔNG ghi CSDL; mọi công cụ chỉ đọc.
 */
@Service
@RequiredArgsConstructor
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    /** Khung prompt dùng chung với dữ liệu train ({@code ai/huan-luyen/sinh_du_lieu.py} đọc đúng file này). */
    static final String MAU_HE_THONG = docTaiNguyen("tro-ly-ai/agent-he-thong.txt").strip();
    /**
     * Phần THAY ĐỔI (hôm nay, danh sách khoa) là tin system thứ hai, đặt SAU phần cố định (quy tắc + 6 công cụ): llama.cpp
     * giữ KV cache phần cố định qua mọi tin, mọi ngày — sang ngày mới chỉ tính lại vài chục token (đo 2026-11-20: không
     * cache thì tin đầu mất ~58 s trên 2 vCPU).
     */
    static final String MAU_NGU_CANH = docTaiNguyen("tro-ly-ai/agent-ngu-canh.txt");
    static final String TRA_LOI_CAP_CUU = "Các dấu hiệu bạn mô tả có thể nguy hiểm. Hãy gọi ngay 115 hoặc đến khoa cấp cứu "
            + "của cơ sở y tế gần nhất, không chờ đặt lịch khám thông thường. Nếu có người bên cạnh, hãy nhờ họ hỗ trợ bạn.";
    private static final String[] THU = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"};
    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final Pattern HOI_GIO = Pattern.compile(
            "(?:(?:bay gio|hien tai|luc nay|gio) )?(?:la )?(?:may gio(?: roi)?|gio hien tai)");
    private static final Pattern HOI_NGAY = Pattern.compile(
            "(?:(hom qua|hom nay|ngay mai|ngay kia) )?(?:la )?"
                    + "(?:thu may|ngay (?:gi|may|bao nhieu)|ngay thang nam(?: hien tai)?|"
                    + "thu may ngay may|ngay may thu may)");
    private static final int SO_GOI_MOI_LUOT = 3;

    private final CurrentUser currentUser;
    private final HoiThoaiService hoiThoaiService;
    private final GoiYKhoaService goiYKhoaService;
    private final MoHinhChuanOpenAi moHinh;
    private final BoCongCu boCongCu;
    private final CheDoLuat cheDoLuat;
    private final HangRaoVao hangRaoVao;
    private final NguoiDungContracts nguoiDung;
    private final TroLyAiProperties cauHinh;
    private final Clock clock;

    @Value("${HIS_AI_CHAT_TU_DO:true}")
    private boolean choChatTuDo = true;

    public boolean chatTuDo() {
        return choChatTuDo;
    }

    public TroLyDto.HoiThoai mo(Long hoSoId) {
        return hoiThoaiService.moHoacTao(currentUser.taiKhoanId(), hoSoId);
    }

    public void dong(long hoiThoaiId) {
        hoiThoaiService.dong(hoiThoaiId, currentUser.taiKhoanId());
    }

    /** Chọn hồ sơ cho phiên — hồ sơ phải thuộc tài khoản, không thì 404 như không tồn tại. */
    public void chonHoSo(long hoiThoaiId, long hoSoId) {
        long taiKhoanId = currentUser.taiKhoanId();
        if (nguoiDung.hoSoCuaTaiKhoan(taiKhoanId).stream().noneMatch(h -> h.id() == hoSoId)) {
            throw Loi.khongTimThay("hồ sơ").ngoaiLe();
        }
        hoiThoaiService.ganHoSo(hoiThoaiId, taiKhoanId, hoSoId);
    }

    public TroLyDto.TraLoi gui(long hoiThoaiId, String noiDung, Long hoSoId) {
        return gui(hoiThoaiId, noiDung, hoSoId, null);
    }

    public TroLyDto.TraLoi gui(long hoiThoaiId, String noiDung, Long hoSoId, GoiYChat goiY) {
        if (goiY == null && !chatTuDo()) {
            throw new Loi("CHAT_TU_DO_TAM_NGUNG", "Trợ lý ảo tạm thời ngưng phục vụ").ngoaiLe();
        }
        long taiKhoanId = currentUser.taiKhoanId();
        String cau = noiDung.strip();
        try (HangRaoVao.Ve ve = hangRaoVao.vao(taiKhoanId)) {
            ZonedDateTime bayGio = ZonedDateTime.now(clock);
            // Nút chọn khoa chỉ chấp nhận tên từ danh mục. Không gửi văn bản tùy ý theo đường gợi ý.
            List<KhoaTroLy> dsKhoa = goiY == null ? List.of() : goiYKhoaService.danhSachKhoa();
            if (goiY == GoiYChat.LICH_THEO_KHOA) {
                if (dsKhoa.stream().noneMatch(k -> cau.equals("Khoa " + k.tenKhoa() + " còn lịch khám không?"))) {
                    throw new Loi("GOI_Y_KHONG_HOP_LE", "Vui lòng chọn lại chuyên khoa.").ngoaiLe();
                }
            } else if (goiY != null && !goiY.nhan.equals(cau)) {
                throw new Loi("GOI_Y_KHONG_HOP_LE", "Vui lòng chọn một nút gợi ý.").ngoaiLe();
            }
            HoiThoaiService.CauHoiDaLuu daLuu = hoiThoaiService.luuCauHoi(hoiThoaiId, taiKhoanId, cau, cauHinh.soTinNhanNguCanh(), hoSoId);
            if (NhanDienCapCuu.laCapCuu(cau)) {
                return new TroLyDto.TraLoi(daLuu.cauHoi(),
                        hoiThoaiService.luuTraLoi(hoiThoaiId, TRA_LOI_CAP_CUU, List.of(), List.of(), null), true,
                        NguonTraLoi.QUY_TAC.name());
            }
            if (goiY == null) {
                String ngayGio = traLoiNgayGio(cau, bayGio);
                if (ngayGio != null) {
                    return new TroLyDto.TraLoi(daLuu.cauHoi(),
                            hoiThoaiService.luuTraLoi(hoiThoaiId, ngayGio, List.of(), List.of(), null), false,
                            NguonTraLoi.QUY_TAC.name());
                }
            }
            String cauTruoc = daLuu.lichSu().reversed().stream().filter(t -> !t.laTroLy()).map(TroLyDto.TinNhan::noiDung)
                    .findFirst().orElse(null);
            NguCanhCongCu nc = new NguCanhCongCu(taiKhoanId, PhamVi.duocTruyXuat(currentUser.vaiTro()), bayGio.toLocalDate(),
                    goiY == null ? goiYKhoaService.danhSachKhoa() : dsKhoa, cau, cauTruoc, daLuu.phien(),
                    Instant.now().plusSeconds(cauHinh.tongGiayCho()));
            KetQuaAgent kq;
            try {
                kq = goiY == null ? cheDoLuat.traLoiTrucTiep(nc).orElseGet(() -> chay(nc, daLuu.lichSu()))
                        : cheDoLuat.traLoiNut(goiY, nc, chatTuDo());
            } catch (LoiMoHinh e) {
                log.warn("Trợ lý chuyển chế độ luật: {}", e.getMessage());
                kq = cheDoLuat.traLoi(nc);
            }
            String traLoi = kq.doMoHinhViet() ? LocDauRa.loc(kq.noiDung(), kq.laTuVan()).cau() : kq.noiDung();
            TroLyDto.TinNhan tl = hoiThoaiService.luuTraLoi(hoiThoaiId, traLoi, kq.the(), kq.nhatKy(), nc.phien());
            return new TroLyDto.TraLoi(daLuu.cauHoi(), tl, false, kq.nguon().name());
        }
    }

    private static String traLoiNgayGio(String cau, ZonedDateTime bayGio) {
        String hoi = VanBan.boDau(VanBan.thuong(cau)).replaceFirst("[?.!]+$", "").strip()
                .replaceFirst(" (?:vay|a|the)$", "");
        if (HOI_GIO.matcher(hoi).matches()) {
            return "Bây giờ là " + bayGio.format(DINH_DANG_GIO) + " theo giờ Việt Nam.";
        }
        var khop = HOI_NGAY.matcher(hoi);
        if (!khop.matches()) {
            return null;
        }
        String moc = khop.group(1);
        LocalDate homNay = bayGio.toLocalDate();
        return switch (moc == null ? "hom nay" : moc) {
            case "hom qua" -> hienNgay("Hôm qua", homNay.minusDays(1));
            case "ngay mai" -> hienNgay("Ngày mai", homNay.plusDays(1));
            case "ngay kia" -> hienNgay("Ngày kia", homNay.plusDays(2));
            default -> hienNgay("Hôm nay", homNay);
        };
    }

    private static String hienNgay(String moc, LocalDate ngay) {
        return moc + " là " + THU[ngay.getDayOfWeek().getValue() - 1] + ", ngày "
                + ngay.format(DINH_DANG_NGAY) + " theo giờ Việt Nam.";
    }

    /** Vòng agent. Công cụ có câu mẫu (thẻ lịch, thông tin, theo dõi) thì dừng ngay, không gọi mô hình lần hai. */
    KetQuaAgent chay(NguCanhCongCu nc, List<TroLyDto.TinNhan> lichSu) {
        List<TinNhanMoHinh> tin = taoTinNhan(nguCanh(nc.homNay(), nc.dsKhoa()), lichSu, nc.cauHoi());
        List<TroLyDto.The> the = new ArrayList<>();
        List<NhatKyCongCu> nhatKy = new ArrayList<>();
        boolean tuVan = false;
        for (int vong = 0; ; vong++) {
            MoHinhChuanOpenAi.PhanHoi ph = moHinh.goi(List.copyOf(tin), boCongCu.dinhNghia(), cauHinh.soTokenToiDa(), cauHinh.nhietDo(),
                    nc.conLai());
            if (ph.goiCongCu().isEmpty() || vong >= cauHinh.soVongToiDa()) {
                if (ph.noiDung().isBlank()) {
                    throw new LoiMoHinh("Mô hình không trả lời sau " + vong + " lượt công cụ", null);
                }
                return new KetQuaAgent(ph.noiDung(), the, nhatKy, NguonTraLoi.MO_HINH_NOI_BO, tuVan, true);
            }
            List<GoiCongCu> goi = ph.goiCongCu().stream().limit(SO_GOI_MOI_LUOT).toList();
            tin.add(TinNhanMoHinh.troLyGoi(ph.noiDung(), goi));
            List<String> cauMau = new ArrayList<>();
            boolean deuCoCauMau = true;
            for (GoiCongCu g : goi) {
                BoCongCu.ThucThi tt = boCongCu.chay(g, nc);
                nhatKy.add(tt.nhatKy());
                the.addAll(tt.ketQua().the());
                tuVan |= tt.ketQua().laTuVan();
                tin.add(TinNhanMoHinh.ketQuaCongCu(g.id(), tt.ketQua().choMoHinh()));
                if (tt.ketQua().coCauMau()) {
                    cauMau.add(tt.ketQua().cauMau());
                } else {
                    deuCoCauMau = false;
                }
            }
            if (deuCoCauMau) {
                return new KetQuaAgent(String.join(" ", cauMau), the, nhatKy, NguonTraLoi.MO_HINH_NOI_BO, tuVan, false);
            }
        }
    }

    /** system cố định → system ngữ cảnh (hôm nay + khoa) → lịch sử → câu hỏi; SĐT, CCCD, email bị che (BR-23). */
    static List<TinNhanMoHinh> taoTinNhan(String nguCanh, List<TroLyDto.TinNhan> lichSu, String cau) {
        List<TinNhanMoHinh> ds = new ArrayList<>();
        ds.add(new TinNhanMoHinh("system", MAU_HE_THONG));
        ds.add(new TinNhanMoHinh("system", nguCanh));
        for (TroLyDto.TinNhan t : lichSu) {
            ds.add(new TinNhanMoHinh(t.laTroLy() ? "assistant" : "user", VanBan.anThongTinCaNhan(t.noiDung())));
        }
        ds.add(new TinNhanMoHinh("user", VanBan.anThongTinCaNhan(cau)));
        return ds;
    }

    /** Giống Canh.ngu_canh() của ai/huan-luyen/sinh_du_lieu.py — đổi một bên thì đổi bên kia và train lại. */
    static String nguCanh(LocalDate homNay, List<KhoaTroLy> dsKhoa) {
        return MAU_NGU_CANH
                .replace("{HOM_NAY}", homNay + " (" + THU[homNay.getDayOfWeek().getValue() - 1] + ")")
                .replace("{DANH_SACH_KHOA}", dsKhoa.stream().map(k -> k.id() + ": " + k.tenKhoa()).collect(Collectors.joining("; ")))
                .strip();
    }

    private static String docTaiNguyen(String duongDan) {
        try (InputStream in = AgentService.class.getClassLoader().getResourceAsStream(duongDan)) {
            if (in == null) {
                throw new IllegalStateException("Thiếu tài nguyên " + duongDan);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
