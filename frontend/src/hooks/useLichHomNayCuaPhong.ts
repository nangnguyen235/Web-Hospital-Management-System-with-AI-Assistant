import { useSnackbar } from 'notistack'
import { useCallback, useEffect, useState } from 'react'
import { layThongBaoLoi } from '../services/api'
import type { Phong } from '../services/danhMuc'
import { lichKhamApi, type Lich } from '../services/lichKham'

/**
 * Phòng điều dưỡng đang làm + lịch khám hôm nay của phòng đó (BR-08, BR-14, BR-15). Đổi phòng thì xóa lịch cũ,
 * tải lại và chọn sẵn lịch đầu tiên. Dùng cho `QuayPage`, `SoThuTuPage`.
 */
export function useLichHomNayCuaPhong() {
  const { enqueueSnackbar } = useSnackbar()
  const [phong, setPhong] = useState<Phong | null>(null)
  const [lich, setLich] = useState<Lich[]>([])
  const [lichId, setLichId] = useState<number | ''>('')

  useEffect(() => {
    if (!phong) return
    let huy = false
    lichKhamApi
      .lichHomNayCuaPhong(phong.id)
      .then((d) => {
        if (huy) return
        setLich(d)
        setLichId(d[0]?.id ?? '')
      })
      .catch((e) => {
        if (huy) return
        setLich([])
        enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
      })
    return () => {
      huy = true
    }
  }, [phong, enqueueSnackbar])

  const chonPhong = useCallback((p: Phong | null) => {
    setPhong(p)
    setLich([])
    setLichId('')
  }, [])

  return { phong, chonPhong, lich, lichId, setLichId }
}
