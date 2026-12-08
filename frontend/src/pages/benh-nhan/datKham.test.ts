import { afterEach, describe, expect, it } from 'vitest'
import { docDon, themKhung, xoaDon, type KhungDaChon } from './datKham'

// mặc định mỗi khung một giờ khác nhau (7h, 8h, 9h…) để không vướng luật trùng giờ
const khung = (khungId: number, khoaId: number, gio = `${String(6 + khungId).padStart(2, '0')}:00`): KhungDaChon => ({
  khungId, lichId: khungId, khoaId, tenKhoa: `Khoa ${khoaId}`, tenBacSi: 'BS', tenPhong: 'P1', tenDichVu: 'Khám', gia: 100000,
  ngay: '2026-11-20', buoi: 'SANG', gio,
})

afterEach(() => xoaDon())

describe('đặt khám: tối đa 3 khung khác khoa (BR-09)', () => {
  it('khung cùng khoa thay khung cũ', () => {
    themKhung(docDon(), khung(1, 1))
    const { don } = themKhung(docDon(), khung(2, 1))
    expect(don?.chon.map((c) => c.khungId)).toEqual([2])
  })

  it('khoa thứ tư bị từ chối', () => {
    themKhung(docDon(), khung(1, 1))
    themKhung(docDon(), khung(2, 2))
    themKhung(docDon(), khung(3, 3))
    const kq = themKhung(docDon(), khung(4, 4))
    expect(kq.loi).toBeTruthy()
    expect(docDon().chon).toHaveLength(3)
  })
})

describe('đặt khám: không trùng giờ giữa các khoa (BR-09)', () => {
  it('khoa khác cùng ngày cùng giờ bị từ chối, giỏ giữ nguyên', () => {
    themKhung(docDon(), khung(1, 1, '08:00 - 09:00'))
    const kq = themKhung(docDon(), khung(2, 2, '08:00 - 09:00'))
    expect(kq.loi).toMatch(/Trùng giờ/)
    expect(docDon().chon.map((c) => c.khungId)).toEqual([1])
  })

  it('khoa khác khác giờ được thêm, tổng giỏ gồm cả hai', () => {
    themKhung(docDon(), khung(1, 1, '08:00 - 09:00'))
    const { don } = themKhung(docDon(), khung(2, 2, '09:00 - 10:00'))
    expect(don?.chon.map((c) => c.khungId)).toEqual([1, 2])
  })

  it('cùng khoa cùng giờ là đổi khung, không báo trùng', () => {
    themKhung(docDon(), khung(1, 1, '08:00 - 09:00'))
    const { don, loi } = themKhung(docDon(), khung(2, 1, '08:00 - 09:00'))
    expect(loi).toBeUndefined()
    expect(don?.chon.map((c) => c.khungId)).toEqual([2])
  })
})
