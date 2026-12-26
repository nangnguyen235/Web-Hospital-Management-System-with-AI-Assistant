import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import type { XetNghiem } from '../../services/hoSoBenhAn'
import { InXetNghiem, InPhieuKham } from './InPhieu'

it('in riêng từng phòng, giữ số và mã, dọn bản in sau khi đóng', () => {
  const ds = [2, 2, 5].map((phongId, id) => ({
    id, phongId, tenPhong: 'P' + phongId, ngay: '2026-12-26', maXetNghiem: 'XN' + id, soThuTu: id + 7,
  } as XetNghiem))
  const print = vi.spyOn(window, 'print').mockImplementation(() => {
    const pages = document.querySelectorAll('#ban-in article')
    expect(pages).toHaveLength(2)
    expect(pages[0]).toHaveTextContent('STT 7, 8')
    expect(pages[0]).not.toHaveTextContent('XN2')
    expect(pages[1]).toHaveTextContent('STT 9')
    expect(pages[1]).toHaveTextContent('XN2')
  })
  render(<InXetNghiem ds={ds} />)
  fireEvent.click(screen.getByRole('button'))
  expect(print).toHaveBeenCalledOnce()
  expect(document.querySelector('#ban-in')).toBeNull()
  print.mockRestore()
})

it('không in khi phiếu chưa được cấp số', () => {
  render(<InPhieuKham p={{ hoTen: 'A', tenPhong: 'P', maPhieu: 'M', ngay: '2026-12-26', soThuTu: -1 }} />)
  expect(screen.queryByText('In phiếu khám')).toBeNull()
})
