import { api } from './api'

/** AI 1 – Chatbot (FR-BN-17, BR-23) — module TroLyAi, chỉ vai trò BENH_NHAN. */
export interface TinNhanChat {
  id: number
  soThuTu: number
  laTroLy: boolean
  noiDung: string
  ngayTao: string
}

export interface HoiThoaiChat {
  id: number
  trangThai: 'DANG_MO' | 'DA_DONG'
  tinNhan: TinNhanChat[]
}

/** Khoa backend chọn theo từ khóa triệu chứng — hiện nút xem bác sĩ của khoa. */
export interface GoiYKhoa {
  khoaId: number
  tenKhoa: string
}

export type NguonTraLoi = 'MO_HINH_NOI_BO' | 'GEMINI' | 'QUY_TAC'

export interface TraLoiChat {
  cauHoi: TinNhanChat
  traLoi: TinNhanChat
  goiY: GoiYKhoa | null
  capCuu: boolean
  nguon: NguonTraLoi
}

/** Mô hình chạy trên CPU của máy chủ: backend chờ mô hình nội bộ tối đa 60 s + Gemini 30 s (Cloudflare cắt ở 100 s). */
const CHO_TRA_LOI_MS = 120_000

export const troLyAiApi = {
  mo: () => api.post<HoiThoaiChat>('/api/tro-ly-ai/hoi-thoai').then((r) => r.data),
  gui: (hoiThoaiId: number, noiDung: string) =>
    api
      .post<TraLoiChat>(`/api/tro-ly-ai/hoi-thoai/${hoiThoaiId}/tin-nhan`, { noiDung }, { timeout: CHO_TRA_LOI_MS })
      .then((r) => r.data),
  dong: (hoiThoaiId: number) => api.post(`/api/tro-ly-ai/hoi-thoai/${hoiThoaiId}/dong`).then(() => undefined),
}
