import { api } from './api'
import type { Buoi } from './lichKham'

/** Trợ lý sức khỏe AI 1 (FR-BN-17, BR-23) — module TroLyAi, chỉ vai trò BENH_NHAN. */

/** Một lịch còn chỗ trong thẻ LICH_KHAM — id lấy từ CSDL, không do mô hình viết. */
export interface LichTrongThe {
  lichKhamId: number
  bacSiId: number
  tenBacSi: string
  khoaId: number
  tenKhoa: string
  ngay: string
  buoi: Buoi
  gia: number | null
  soChoCon: number
}

export type MucThongTin = 'PHIEU_KHAM' | 'DON_THUOC' | 'NHAC_THUOC' | 'LICH_SU_KHAM' | 'LICH_SAP_TOI' | 'THANH_TOAN_KHAM'
export type GoiYChat = 'TIM_LICH' | 'LICH_CUA_TOI' | 'XEM_VE' | 'THANH_TOAN' | 'DOI_LICH' | 'HUY_LICH' | 'GOI_Y_KHOA' | 'LICH_THEO_KHOA'

/** Thẻ hiện dưới câu trả lời. Thẻ chỉ chứa id + dữ liệu công khai; dữ liệu cá nhân giao diện tự lấy bằng API có sẵn. */
export type TheTroLy =
  | { loai: 'DANH_MUC_KHOA'; duLieu: Record<string, never> }
  | { loai: 'CHON_KHOA_LICH'; duLieu: { tenKhoa: string[] } }
  | { loai: 'LICH_KHAM'; duLieu: { khoaId: number | null; bacSiId: number | null; lich: LichTrongThe[] } }
  | { loai: 'THONG_TIN'; duLieu: { muc: MucThongTin; hoSoId: number } }
  | {
      loai: 'THEO_DOI'
      duLieu: {
        hoSoId: number
        daUong: number
        boQua: number
        chuaXacNhan: number
        ngayKhamGanNhat: string | null
        ngayTaiKham: string | null
        quaHanTaiKham: boolean
        bacSiId: number | null
        khoaId: number | null
        tenKhoa: string | null
      }
    }
  | { loai: 'CHON_HO_SO'; duLieu: { muc: string } }
  | { loai: 'GOI_Y_KHOA'; duLieu: { khoaId: number; tenKhoa: string } }
  | { loai: 'NGUON'; duLieu: { nguon: { taiLieu: string; tieuDe: string }[] } }

export interface TinNhanChat {
  id: number
  soThuTu: number
  laTroLy: boolean
  noiDung: string
  ngayTao: string
  the: TheTroLy[]
}

export interface HoiThoaiChat {
  id: number
  trangThai: 'DANG_MO' | 'DA_DONG'
  /** Hồ sơ đang chọn trong phiên (memory của trợ lý). */
  hoSoId: number | null
  tinNhan: TinNhanChat[]
}

/** MO_HINH_NOI_BO: mô hình nhóm tự fine-tune; QUY_TAC: luật cấp cứu; CHE_DO_LUAT: ai-model lỗi, backend tự chạy công cụ. */
export type NguonTraLoi = 'MO_HINH_NOI_BO' | 'QUY_TAC' | 'CHE_DO_LUAT'

export interface TraLoiChat {
  cauHoi: TinNhanChat
  traLoi: TinNhanChat
  capCuu: boolean
  nguon: NguonTraLoi
}

/** Backend giới hạn mỗi tin 45 s (mô hình chạy CPU, quá giờ thì chế độ luật); Cloudflare cắt ở 100 s. */
const CHO_TRA_LOI_MS = 60_000
const goc = '/api/tro-ly-ai/hoi-thoai'

export const troLyAiApi = {
  chatTuDo: () => api.get<boolean>(`${goc}/chat-tu-do`).then(r => r.data),
  mo: (hoSoId: number | null = null) =>
    api.post<HoiThoaiChat>(goc, null, { params: { hoSoId } }).then((r) => r.data),
  gui: (hoiThoaiId: number, noiDung: string, hoSoId: number | null = null, goiY?: GoiYChat) =>
    api.post<TraLoiChat>(`${goc}/${hoiThoaiId}/tin-nhan`, { noiDung, hoSoId, goiY }, { timeout: CHO_TRA_LOI_MS }).then((r) => r.data),
  chonHoSo: (hoiThoaiId: number, hoSoId: number) => api.put(`${goc}/${hoiThoaiId}/ho-so`, { hoSoId }).then(() => undefined),
  dong: (hoiThoaiId: number) => api.post(`${goc}/${hoiThoaiId}/dong`).then(() => undefined),
}
