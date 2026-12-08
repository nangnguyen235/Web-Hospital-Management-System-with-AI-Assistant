import { useEffect, useState } from 'react'
import { coChuyenDong } from '../../theme'

const THOI_GIAN = 1100

/** Số liệu đếm từ 0 lên giá trị thật (ease-out); "giảm chuyển động" hoặc chưa có dữ liệu thì hiện thẳng. */
export default function SoDem({ giaTri }: { giaTri: number | null | undefined }) {
  const [dong] = useState(coChuyenDong)
  const [hienTai, setHienTai] = useState(0)

  useEffect(() => {
    if (giaTri == null || !dong) return
    let id = 0
    const batDau = performance.now()
    const buoc = (bayGio: number) => {
      const p = Math.min(1, (bayGio - batDau) / THOI_GIAN)
      setHienTai(Math.round(giaTri * (1 - Math.pow(1 - p, 3))))
      if (p < 1) id = requestAnimationFrame(buoc)
    }
    id = requestAnimationFrame(buoc)
    return () => cancelAnimationFrame(id)
  }, [giaTri, dong])

  if (giaTri == null) return <>—</>
  return <>{(dong ? hienTai : giaTri).toLocaleString('vi-VN')}</>
}
