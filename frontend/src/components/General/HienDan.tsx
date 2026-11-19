import Box from '@mui/material/Box'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import { CHUYEN_DONG, coChuyenDong } from '../../theme'

interface Props {
  children: ReactNode
  /** Độ trễ (ms) để các phần tử cùng hàng hiện so le. */
  tre?: number
  /** Kéo cao bằng ô chứa (thẻ trong Grid). */
  caoDay?: boolean
}

/**
 * Hiện dần khi cuộn tới (mờ → rõ, trượt lên 20 px). Không có IntersectionObserver hoặc máy bật
 * "giảm chuyển động" thì hiện ngay — nội dung luôn đọc được.
 */
export default function HienDan({ children, tre = 0, caoDay = false }: Props) {
  const ref = useRef<HTMLDivElement>(null)
  const [hien, setHien] = useState(() => !coChuyenDong() || typeof IntersectionObserver === 'undefined')

  useEffect(() => {
    const el = ref.current
    if (hien || !el) return
    const io = new IntersectionObserver(
      ([muc]) => {
        if (muc.isIntersecting) {
          setHien(true)
          io.disconnect()
        }
      },
      { rootMargin: '0px 0px -8% 0px' },
    )
    io.observe(el)
    return () => io.disconnect()
  }, [hien])

  const t = `${CHUYEN_DONG.cham + 50}ms ${CHUYEN_DONG.ra} ${tre}ms`
  return (
    <Box
      ref={ref}
      sx={{
        height: caoDay ? '100%' : undefined,
        opacity: hien ? 1 : 0,
        transform: hien ? 'none' : 'translateY(20px)',
        transition: `opacity ${t}, transform ${t}`,
      }}
    >
      {children}
    </Box>
  )
}
