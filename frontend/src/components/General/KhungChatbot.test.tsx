import { fireEvent, render, screen } from '@testing-library/react'
import { SnackbarProvider } from 'notistack'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../auth/AuthProvider'
import { KHOA_TOKEN } from '../../services/api'
import { troLyAiApi, type TraLoiChat } from '../../services/troLyAi'
import KhungChatbot from './KhungChatbot'

vi.mock('../../services/troLyAi', () => ({
  troLyAiApi: { mo: vi.fn(), gui: vi.fn(), dong: vi.fn() },
}))

const taoToken = (payload: object) =>
  `x.${btoa(String.fromCharCode(...new TextEncoder().encode(JSON.stringify(payload))))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '')}.y`

const tin = (id: number, laTroLy: boolean, noiDung: string) => ({ id, soThuTu: id, laTroLy, noiDung, ngayTao: '2026-11-18T10:00:00' })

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
  afterEach(() => localStorage.clear())

  it('chưa đăng nhập thì mời đăng nhập, không gọi API', () => {
    hien()
    expect(screen.getByRole('button', { name: 'Đăng nhập để trò chuyện' })).toBeInTheDocument()
    expect(troLyAiApi.mo).not.toHaveBeenCalled()
  })

  describe('bệnh nhân đã đăng nhập', () => {
    beforeEach(() => {
      vi.mocked(troLyAiApi.mo).mockReset().mockResolvedValue({ id: 5, trangThai: 'DANG_MO', tinNhan: [] })
      localStorage.setItem(KHOA_TOKEN, taoToken({ tai_khoan_id: '1', vai_tro: 'BENH_NHAN', exp: Date.now() / 1000 + 3600 }))
    })

    it('gửi câu hỏi, hiện câu trả lời và nút xem bác sĩ của khoa gợi ý', async () => {
      const kq: TraLoiChat = {
        cauHoi: tin(1, false, 'Tôi bị đau họng'),
        traLoi: tin(2, true, 'Bạn nên khám khoa Tai Mũi Họng.'),
        goiY: { khoaId: 5, tenKhoa: 'Tai Mũi Họng' },
        capCuu: false,
        nguon: 'MO_HINH_NOI_BO',
      }
      vi.mocked(troLyAiApi.gui).mockResolvedValue(kq)
      hien()
      await gui('Tôi bị đau họng')
      expect(await screen.findByText('Bạn nên khám khoa Tai Mũi Họng.')).toBeInTheDocument()
      expect(troLyAiApi.gui).toHaveBeenCalledWith(5, 'Tôi bị đau họng')
      expect(screen.getByRole('button', { name: 'Xem bác sĩ khoa Tai Mũi Họng' })).toBeInTheDocument()
    })

    it('ca cấp cứu hiện nút gọi 115', async () => {
      vi.mocked(troLyAiApi.gui).mockResolvedValue({
        cauHoi: tin(1, false, 'Bố tôi khó thở'),
        traLoi: tin(2, true, 'Hãy gọi ngay 115.'),
        goiY: null,
        capCuu: true,
        nguon: 'QUY_TAC',
      })
      hien()
      await gui('Bố tôi khó thở')
      expect(await screen.findByRole('link', { name: 'Gọi 115' })).toHaveAttribute('href', 'tel:115')
    })
  })
})
