import { useSnackbar } from 'notistack'
import { useState } from 'react'
import { layThongBaoLoi } from '../services/api'

interface TuyChon<T, G> {
  /** Giá trị form khi thêm mới. */
  trong: G
  /** Giá trị form khi sửa bản ghi có sẵn. */
  tuBanGhi: (b: T) => G
  /** Kiểm trước khi gửi; sai thì không gửi (ô lỗi hiện nhờ `daGui`). */
  hopLe: (g: G) => boolean
  tao: (g: G) => Promise<unknown>
  sua: (id: number, g: G) => Promise<unknown>
  xoa: (id: number) => Promise<unknown>
  khoiPhuc: (id: number) => Promise<unknown>
  /** Tải lại bảng sau khi lưu, xóa, khôi phục. */
  lamMoi: () => void
  thongBaoLuu: (laSua: boolean) => string
  /** Có thì báo toast sau khi xóa/khôi phục. */
  thongBaoDoiTrangThai?: (daXoa: boolean) => string
}

/**
 * Phần dùng chung của trang danh mục Admin (Khoa, Phòng, Dịch vụ, Thuốc): mở/đóng DialogForm, bản ghi đang sửa,
 * lưu (tạo hoặc sửa), xóa/khôi phục qua DialogConfirm, toast lỗi.
 */
export function useFormQuanLy<T extends { id: number; daXoa: boolean }, G>(o: TuyChon<T, G>) {
  const { enqueueSnackbar } = useSnackbar()
  const [form, setForm] = useState<{ banGhi: T | null; g: G } | null>(null)
  const [daGui, setDaGui] = useState(false)
  const [dangGui, setDangGui] = useState(false)
  const [xacNhan, setXacNhan] = useState<T | null>(null)
  const loi = (e: unknown) => enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })

  const mo = (banGhi: T | null) => {
    setDaGui(false)
    setForm({ banGhi, g: banGhi ? o.tuBanGhi(banGhi) : o.trong })
  }
  const dong = () => setForm(null)
  const sua = (p: Partial<G>) => form && setForm({ ...form, g: { ...form.g, ...p } })

  const luu = async () => {
    if (!form) return
    setDaGui(true)
    if (!o.hopLe(form.g)) return
    setDangGui(true)
    try {
      if (form.banGhi) await o.sua(form.banGhi.id, form.g)
      else await o.tao(form.g)
      enqueueSnackbar(o.thongBaoLuu(Boolean(form.banGhi)), { variant: 'success' })
      setForm(null)
      o.lamMoi()
    } catch (e) {
      loi(e)
    } finally {
      setDangGui(false)
    }
  }

  const doiTrangThai = async () => {
    if (!xacNhan) return
    try {
      if (xacNhan.daXoa) await o.khoiPhuc(xacNhan.id)
      else await o.xoa(xacNhan.id)
      if (o.thongBaoDoiTrangThai) enqueueSnackbar(o.thongBaoDoiTrangThai(xacNhan.daXoa), { variant: 'success' })
      o.lamMoi()
    } catch (e) {
      loi(e)
    } finally {
      setXacNhan(null)
    }
  }

  return { form, g: form?.g, daGui, dangGui, mo, dong, sua, luu, xacNhan, setXacNhan, doiTrangThai }
}
