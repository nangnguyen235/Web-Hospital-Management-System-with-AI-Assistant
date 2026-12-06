import { describe, expect, it } from 'vitest'
import { CAC_THU, tenThu } from './lichKham'

describe('tenThu: quy ước thu_trong_tuan 1 = Chủ nhật … 7 = Thứ 7 (backend getDayOfWeek() % 7 + 1)', () => {
  it('20/11/2026 là thứ Sáu → backend trả 6 → "Thứ 6"', () => {
    const thu = (new Date(2026, 10, 20).getDay() % 7) + 1 // JS: 0 = CN → 1 như backend
    expect(thu).toBe(6)
    expect(tenThu(thu)).toBe('Thứ 6')
  })

  it('1 là Chủ nhật, 2 là Thứ 2, 7 là Thứ 7', () => {
    expect(tenThu(1)).toBe('Chủ nhật')
    expect(tenThu(2)).toBe('Thứ 2')
    expect(tenThu(7)).toBe('Thứ 7')
  })

  it('hiển thị Thứ 2 trước, Chủ nhật cuối', () => {
    expect(CAC_THU.map(tenThu)).toEqual(['Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7', 'Chủ nhật'])
  })
})
