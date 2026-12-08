package vn.nhom6.his.trolyai.agent.services;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts;
import vn.nhom6.his.contracts.danhmuc.DanhMucContracts.KhoaTroLy;
import vn.nhom6.his.shared.kernel.util.VanBan;
import vn.nhom6.his.trolyai.agent.hangrao.LuatTroLy;
import vn.nhom6.his.trolyai.chung.config.TroLyAiProperties;

/**
 * Chọn khoa theo luật (BR-23): khớp {@code dm_khoa.tu_khoa_trieu_chung} trọn chữ, điểm = tổng độ dài từ khóa khớp
 * ("đau bụng dưới" thắng "đau bụng"). Công cụ {@code goi_y_khoa} và chế độ luật dùng chung; mô hình không tự chọn khoa.
 */
@Service
@RequiredArgsConstructor
public class GoiYKhoaService {


    private final DanhMucContracts danhMuc;
    private final TroLyAiProperties cauHinh;

    public List<KhoaTroLy> danhSachKhoa() {
        return danhMuc.danhSachKhoaChoTroLy();
    }

    /** Khớp câu hiện tại; không được thì câu trước của bệnh nhân (hỏi tiếp "vậy đặt thế nào?"); rồi khoa mặc định. */
    public Optional<KhoaTroLy> goiY(List<KhoaTroLy> dsKhoa, String cau, String cauTruoc) {
        Optional<KhoaTroLy> khoa = khop(dsKhoa, cau);
        if (khoa.isEmpty() && cauTruoc != null) {
            khoa = khop(dsKhoa, cauTruoc);
        }
        if (khoa.isEmpty() && coTrieuChungChung(cau) && cauHinh.khoaMacDinh() != null) {
            khoa = dsKhoa.stream().filter(k -> k.tenKhoa().equalsIgnoreCase(cauHinh.khoaMacDinh().strip())).findFirst();
        }
        return khoa;
    }

    public static Optional<KhoaTroLy> khop(List<KhoaTroLy> dsKhoa, String cau) {
        String t = VanBan.thuong(cau);
        String k = VanBan.boDau(t);
        boolean cauCoDau = VanBan.coDau(t);
        KhoaTroLy tot = null;
        int diemTot = 0;
        for (KhoaTroLy khoa : dsKhoa) {
            int diem = 0;
            for (String tu : tuKhoa(khoa)) {
                // Câu có dấu: so nguyên văn ("ho" chỉ khớp chữ "ho", không khớp "hồ", "họ"); thêm so bỏ dấu cho từ khóa
                // Admin gõ không dấu. Câu không dấu: so bản bỏ dấu, bỏ từ khóa quá ngắn.
                String tuKhongDau = VanBan.boDau(tu);
                boolean duDai = tuKhongDau.length() >= LuatTroLy.LUAT.doDaiToiThieuKhongDau();
                boolean khopDuoc = cauCoDau
                        ? VanBan.chuaCum(t, tu) || (!VanBan.coDau(tu) && duDai && VanBan.chuaCum(k, tu))
                        : duDai && VanBan.chuaCum(k, tuKhongDau);
                if (khopDuoc) {
                    diem += tu.length();
                }
            }
            if (diem > diemTot) {
                tot = khoa;
                diemTot = diem;
            }
        }
        return Optional.ofNullable(tot);
    }

    private static List<String> tuKhoa(KhoaTroLy khoa) {
        if (khoa.tuKhoaTrieuChung() == null) {
            return List.of();
        }
        return Arrays.stream(khoa.tuKhoaTrieuChung().split("[,;\\n]")).map(VanBan::thuong).filter(s -> !s.isEmpty()).toList();
    }

    public static boolean coTrieuChungChung(String cau) {
        String t = VanBan.thuong(cau);
        String k = VanBan.boDau(t);
        return LuatTroLy.LUAT.trieuChungChung().stream().anyMatch(c -> VanBan.chuaCum(t, c))
                || LuatTroLy.LUAT.trieuChungChungKhongDau().stream().anyMatch(c -> VanBan.chuaCum(k, c));
    }
}
