import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { SnackbarProvider } from 'notistack'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../auth/AuthProvider'
import { KHOA_TOKEN } from '../../services/api'
import { hoSoBenhAnApi } from '../../services/hoSoBenhAn'
import { nguoiDungApi } from '../../services/nguoiDung'
import { troLyAiApi, type TheTroLy, type TraLoiChat } from '../../services/troLyAi'
import KhungChatbot from './KhungChatbot'

vi.mock('../../services/troLyAi', () => ({
  troLyAiApi: { mo: vi.fn(), chatTuDo: vi.fn(), gui: vi.fn(), dong: vi.fn(), chonHoSo: vi.fn() },
}))
vi.mock('../../services/nguoiDung', () => ({ nguoiDungApi: { hoSo: vi.fn(), bacSi: vi.fn() } }))
vi.mock('../../services/hoSoBenhAn', () => ({ hoSoBenhAnApi: { nhacThuoc: vi.fn(), lichSu: vi.fn(), benhAnCuaToi: vi.fn() } }))

const taoToken = (payload: object) =>
  `x.${btoa(String.fromCharCode(...new TextEncoder().encode(JSON.stringify(payload))))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '')}.y`

const tin = (id: number, laTroLy: boolean, noiDung: string, the: TheTroLy[] = []) => ({
  id,
  soThuTu: id,
  laTroLy,
  noiDung,
  ngayTao: '2026-11-20T10:00:00',
  the,
})

const traLoi = (cau: string, tl: string, the: TheTroLy[] = [], capCuu = false): TraLoiChat => ({
  cauHoi: tin(1, false, cau),
  traLoi: tin(2, true, tl, the),
  capCuu,
  nguon: capCuu ? 'QUY_TAC' : 'MO_HINH_NOI_BO',
})

function hien() {
  render(
    <SnackbarProvider>
      <MemoryRouter>
        <AuthProvider>
          <KhungChatbot onDong={() => undefined} />
        </AuthProvider>
      </MemoryRouter>
    </SnackbarProvider>,
  )
}

async function gui(noiDung: string) {
  fireEvent.change(await screen.findByLabelText('Nội dung tin nhắn'), { target: { value: noiDung } })
  fireEvent.click(screen.getByRole('button', { name: 'Gửi' }))
}

describe('KhungChatbot (FR-BN-17)', () => {
  afterEach(() => { localStorage.clear(); sessionStorage.clear() })

  it('chưa đăng nhập thì mời đăng nhập, không gọi API', () => {
    hien()
    expect(screen.getByRole('button', { name: 'Đăng nhập để trò chuyện' })).toBeInTheDocument()
    expect(troLyAiApi.mo).not.toHaveBeenCalled()
  })

  describe('bệnh nhân đã đăng nhập', () => {
    beforeEach(() => {
      vi.mocked(troLyAiApi.chatTuDo).mockReset().mockResolvedValue(true)
      vi.mocked(nguoiDungApi.hoSo).mockReset().mockResolvedValue([])
      vi.mocked(troLyAiApi.mo).mockReset().mockResolvedValue({ id: 5, trangThai: 'DANG_MO', hoSoId: null, tinNhan: [] })
      vi.mocked(troLyAiApi.gui).mockReset()
      localStorage.setItem(KHOA_TOKEN, taoToken({ tai_khoan_id: '1', vai_tro: 'BENH_NHAN', exp: Date.now() / 1000 + 3600 }))
    })

    it('tìm lịch từ màn hình đầu rồi chọn khoa từ câu trả lời', async () => {
      vi.mocked(troLyAiApi.chatTuDo).mockResolvedValue(false)
      vi.mocked(troLyAiApi.gui)
        .mockResolvedValueOnce(traLoi('Tìm lịch khám', 'Bạn muốn tìm lịch khám của khoa nào?', [
          { loai: 'CHON_KHOA_LICH', duLieu: { tenKhoa: ['Tim mạch'] } },
        ]))
        .mockResolvedValueOnce(traLoi('Khoa Tim mạch còn lịch khám không?', 'Chưa có lịch còn chỗ.'))
      hien()
      const tim = await screen.findByRole('button', { name: 'Tìm lịch khám' })
      await waitFor(() => expect(tim).toBeEnabled())
      expect(await screen.findByText('Trợ lý ảo tạm thời ngưng phục vụ')).toBeInTheDocument()
      expect(screen.getByLabelText('Nội dung tin nhắn')).toBeDisabled()
      expect(screen.getByRole('link', { name: 'danh sách bác sĩ' })).toHaveAttribute('href', '/tim-bac-si')
      fireEvent.click(tim)
      fireEvent.click(await screen.findByRole('button', { name: 'Tim mạch' }))
      expect(await screen.findByText('Chưa có lịch còn chỗ.')).toBeInTheDocument()
      expect(troLyAiApi.gui).toHaveBeenLastCalledWith(5, 'Khoa Tim mạch còn lịch khám không?', null, 'LICH_THEO_KHOA')
      for (const name of ['Tìm lịch khám', 'Xem lịch của tôi', 'Xem vé', 'Thanh toán khám', 'Đổi lịch', 'Hủy lịch', 'Tôi nên khám khoa nào']) {
        expect(screen.getByRole('button', { name })).toBeEnabled()
      }
    })

    it('gửi câu hỏi, hiện câu trả lời và thẻ gợi ý khoa', async () => {
      vi.mocked(troLyAiApi.gui).mockResolvedValue(
        traLoi('Tôi bị đau họng', 'Bạn nên khám khoa Tai Mũi Họng.', [
          { loai: 'GOI_Y_KHOA', duLieu: { khoaId: 5, tenKhoa: 'Tai Mũi Họng' } },
          { loai: 'NGUON', duLieu: { nguon: [{ taiLieu: 'cac-khoa', tieuDe: 'Tai Mũi Họng' }] } },
        ]),
      )
      hien()
      await gui('Tôi bị đau họng')
      expect(await screen.findByText('Bạn nên khám khoa Tai Mũi Họng.')).toBeInTheDocument()
      expect(troLyAiApi.gui).toHaveBeenCalledWith(5, 'Tôi bị đau họng', null)
      expect(screen.getByRole('button', { name: 'Xem bác sĩ khoa Tai Mũi Họng' })).toBeInTheDocument()
      expect(screen.getByText('Nguồn: Tai Mũi Họng')).toBeInTheDocument()
    })

    it('thẻ lịch có nút đặt lịch, bấm thì ghi đơn đặt khám kênh CHATBOT', async () => {
      vi.mocked(nguoiDungApi.bacSi).mockResolvedValue({
        id: 3, hoTen: 'BS. Hùng', gioiTinh: 'NAM', hocHam: 'TS', khoaId: 9, tenKhoa: 'Tim mạch', diemDanhGia: null, anhDaiDienUrl: null,
      })
      vi.mocked(troLyAiApi.gui).mockResolvedValue(
        traLoi('Khoa tim còn lịch không?', 'Đây là các lịch còn chỗ.', [
          {
            loai: 'LICH_KHAM',
            duLieu: {
              khoaId: 9,
              bacSiId: null,
              lich: [{ lichKhamId: 55, bacSiId: 3, tenBacSi: 'BS. Hùng', khoaId: 9, tenKhoa: 'Tim mạch', ngay: '2026-11-22', buoi: 'SANG', gia: 150000, soChoCon: 4 }],
            },
          },
        ]),
      )
      hien()
      await gui('Khoa tim còn lịch không?')
      expect(await screen.findByText('BS. Hùng')).toBeInTheDocument()
      expect(screen.getByText(/22\/11\/2026 · Sáng · Tim mạch · còn 4 chỗ/)).toBeInTheDocument()
      fireEvent.click(screen.getByRole('button', { name: 'Đặt lịch này' }))
      await waitFor(() => expect(nguoiDungApi.bacSi).toHaveBeenCalledWith(3))
      await waitFor(() => expect(JSON.parse(sessionStorage.getItem('thehos_dat_kham') ?? '{}')).toMatchObject({ kenhDat: 'CHATBOT', bacSi: { id: 3 } }))
    })

    it('thẻ chọn hồ sơ: chọn xong thì lưu vào phiên và hỏi lại câu trước', async () => {
      vi.mocked(nguoiDungApi.hoSo).mockResolvedValueOnce([]).mockResolvedValue([{ id: 11, hoTen: 'Hồ Sơ Một' }, { id: 12, hoTen: 'Hồ Sơ Hai' }] as never)
      vi.mocked(troLyAiApi.chonHoSo).mockResolvedValue(undefined)
      vi.mocked(hoSoBenhAnApi.nhacThuoc).mockResolvedValue([])
      vi.mocked(troLyAiApi.gui)
        .mockResolvedValueOnce(traLoi('Nhắc thuốc của tôi', 'Bạn chọn hồ sơ nhé.', [{ loai: 'CHON_HO_SO', duLieu: { muc: 'NHAC_THUOC' } }]))
        .mockResolvedValueOnce(traLoi('Nhắc thuốc của tôi', 'Đây là lịch nhắc uống thuốc.', [{ loai: 'THONG_TIN', duLieu: { muc: 'NHAC_THUOC', hoSoId: 12 } }]))
      hien()
      await gui('Nhắc thuốc của tôi')
      fireEvent.click(await screen.findByRole('button', { name: 'Hồ Sơ Hai' }))
      await waitFor(() => expect(troLyAiApi.chonHoSo).toHaveBeenCalledWith(5, 12))
      await waitFor(() => expect(troLyAiApi.gui).toHaveBeenLastCalledWith(5, 'Nhắc thuốc của tôi', null))
      expect(await screen.findByText('Chưa bật nhắc uống thuốc nào.')).toBeInTheDocument()
      expect(hoSoBenhAnApi.nhacThuoc).toHaveBeenCalledWith(12)
    })

    it('đổi hồ sơ mở đúng lịch sử và gửi đúng danh tính của lượt chat', async () => {
      vi.mocked(nguoiDungApi.hoSo).mockResolvedValue([{ id: 11, hoTen: 'An' }, { id: 12, hoTen: 'Bình' }] as never)
      vi.mocked(troLyAiApi.mo).mockImplementation(async id => ({
        id: id === 11 ? 51 : 52, trangThai: 'DANG_MO', hoSoId: id ?? null,
        tinNhan: [tin(5, false, id === 11 ? 'Lịch sử của An' : 'Lịch sử của Bình')],
      }))
      vi.mocked(troLyAiApi.gui).mockResolvedValue(traLoi('Xin chào', 'Chào bạn'))
      hien()
      expect(await screen.findByText('Lịch sử của An')).toBeInTheDocument()
      fireEvent.mouseDown(screen.getByRole('combobox', { name: 'Hỏi cho hồ sơ' }))
      fireEvent.click(await screen.findByRole('option', { name: /Bình/ }))
      expect(await screen.findByText('Lịch sử của Bình')).toBeInTheDocument()
      expect(screen.queryByText('Lịch sử của An')).not.toBeInTheDocument()
      await gui('Xin chào')
      expect(troLyAiApi.gui).toHaveBeenCalledWith(52, 'Xin chào', 12)
    })

    it('ca cấp cứu hiện nút gọi 115', async () => {
      vi.mocked(troLyAiApi.gui).mockResolvedValue(traLoi('Bố tôi khó thở', 'Hãy gọi ngay 115.', [], true))
      hien()
      await gui('Bố tôi khó thở')
      expect(await screen.findByRole('link', { name: 'Gọi 115' })).toHaveAttribute('href', 'tel:115')
    })
  })
})
