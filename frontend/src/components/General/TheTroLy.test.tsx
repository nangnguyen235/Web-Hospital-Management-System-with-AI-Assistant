import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { SnackbarProvider } from 'notistack'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { nguoiDungApi, type BacSiCongKhai } from '../../services/nguoiDung'
import type { TheTroLy as KieuThe } from '../../services/troLyAi'
import { docDon, ghiDon, xoaDon } from '../../pages/benh-nhan/datKham'
import TheTroLy from './TheTroLy'

vi.mock('../../services/nguoiDung', () => ({ nguoiDungApi: { bacSi: vi.fn() } }))

const THE: KieuThe = {
  loai: 'LICH_KHAM',
  duLieu: {
    khoaId: 1,
    bacSiId: 7,
    lich: [{ lichKhamId: 3, bacSiId: 7, tenBacSi: 'BS A', khoaId: 1, tenKhoa: 'Nội', ngay: '2026-11-23', buoi: 'SANG', gia: 150000, soChoCon: 4 }],
  },
}

function hien(hoSoPhien: number | null) {
  render(
    <SnackbarProvider>
      <MemoryRouter initialEntries={['/']}>
        <Routes>
          <Route path="/" element={<TheTroLy the={THE} onDong={() => undefined} onChonHoSo={() => undefined} hoSoPhien={hoSoPhien} />} />
          <Route path="/dat-kham/chon-ngay" element={<p>trang chọn ngày</p>} />
          <Route path="/dat-kham/chon-ho-so" element={<p>trang chọn hồ sơ</p>} />
        </Routes>
      </MemoryRouter>
    </SnackbarProvider>,
  )
}

describe('Thẻ lịch của trợ lý — "Đặt lịch này"', () => {
  afterEach(() => xoaDon())

  it('hồ sơ còn sót từ lượt đặt khác thì bỏ và qua bước chọn hồ sơ', async () => {
    vi.mocked(nguoiDungApi.bacSi).mockResolvedValue({ id: 7 } as BacSiCongKhai)
    ghiDon({ hoSoId: 3, hoTen: 'Người thân A' })
    hien(5)
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch này/ }))
    await waitFor(() => expect(screen.getByText('trang chọn hồ sơ')).toBeInTheDocument())
    expect(docDon()).toMatchObject({ hoSoId: null, kenhDat: 'CHATBOT' })
  })

  it('đơn đang lưu trùng hồ sơ của phiên thì đi thẳng tới chọn ngày', async () => {
    vi.mocked(nguoiDungApi.bacSi).mockResolvedValue({ id: 7 } as BacSiCongKhai)
    ghiDon({ hoSoId: 5, hoTen: 'Tôi' })
    hien(5)
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch này/ }))
    await waitFor(() => expect(screen.getByText('trang chọn ngày')).toBeInTheDocument())
    expect(docDon()).toMatchObject({ hoSoId: 5, kenhDat: 'CHATBOT' })
  })
})
