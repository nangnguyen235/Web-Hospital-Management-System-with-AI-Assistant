import { act, render, screen } from '@testing-library/react'
import { afterEach, expect, it } from 'vitest'
import { KHOA_HO_TEN, KHOA_TOKEN } from '../services/api'
import { AuthProvider } from './AuthProvider'
import type { VaiTro } from './jwt'
import { useAuth } from './useAuth'

function token(vaiTro: VaiTro, id: number) {
  const payload = btoa(JSON.stringify({ vai_tro: vaiTro, tai_khoan_id: id, exp: Date.now() / 1000 + 60 }))
  return `header.${payload}.signature`
}

function PhienHienTai() {
  const { thongTin, hoTen } = useAuth()
  return <span>{thongTin ? `${thongTin.vaiTro} ${thongTin.taiKhoanId} ${hoTen}` : 'Khách'}</span>
}

function phienTabKhac(vaiTro: VaiTro, id: number, hoTen: string) {
  const tokenMoi = token(vaiTro, id)
  localStorage.setItem(KHOA_TOKEN, tokenMoi)
  localStorage.setItem(KHOA_HO_TEN, hoTen)
  window.dispatchEvent(new StorageEvent('storage', { key: KHOA_TOKEN, newValue: tokenMoi, storageArea: localStorage }))
}

afterEach(() => localStorage.clear())

it('đồng bộ vai trò và người dùng khi đăng nhập hoặc đăng xuất ở tab khác', () => {
  phienTabKhac('BENH_NHAN', 1, 'Bệnh nhân')
  render(<AuthProvider><PhienHienTai /></AuthProvider>)
  expect(screen.getByText('BENH_NHAN 1 Bệnh nhân')).toBeInTheDocument()

  act(() => phienTabKhac('BAC_SI', 2, 'Bác sĩ'))
  expect(screen.getByText('BAC_SI 2 Bác sĩ')).toBeInTheDocument()

  act(() => phienTabKhac('BENH_NHAN', 3, 'Bệnh nhân khác'))
  expect(screen.getByText('BENH_NHAN 3 Bệnh nhân khác')).toBeInTheDocument()

  act(() => {
    localStorage.clear()
    window.dispatchEvent(new StorageEvent('storage', { key: null, storageArea: localStorage }))
  })
  expect(screen.getByText('Khách')).toBeInTheDocument()
})
