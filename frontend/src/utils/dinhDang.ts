/** Hàm định dạng thuần dùng chung (không gọi API). `services/` chỉ chứa hàm gọi API và kiểu dữ liệu. */

export const dinhDangTien = (so: number | null | undefined) =>
  so == null ? '—' : new Intl.NumberFormat('vi-VN').format(so) + ' đ'

/** Ngày dạng yyyy-MM-dd theo giờ máy (giờ Việt Nam ở client người dùng). */
export const ngayISO = (d: Date) => {
  const z = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}`
}

export const congNgay = (iso: string, soNgay: number) => {
  const [y, m, d] = iso.split('-').map(Number)
  return ngayISO(new Date(y, m - 1, d + soNgay))
}

/** yyyy-MM-dd → dd/MM/yyyy */
export const hienNgay = (iso: string | null | undefined) => {
  if (!iso) return '—'
  const [y, m, d] = iso.slice(0, 10).split('-')
  return `${d}/${m}/${y}`
}

export const hienNgayGio = (iso: string | null | undefined) =>
  iso ? `${iso.slice(11, 16)} ${hienNgay(iso)}` : '—'
