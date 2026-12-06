import Box from '@mui/material/Box'
import type { ReactNode } from 'react'
import { CHUYEN_DONG, hoatCanh } from '../../theme'

/** Hiệu ứng vào trang khi đổi route: mờ → rõ + trượt lên nhẹ. `khoa` đổi thì chạy lại. */
export default function ChuyenTrang({ khoa, children }: { khoa: string; children: ReactNode }) {
  return (
    <Box key={khoa} sx={{ animation: hoatCanh('hienLen', CHUYEN_DONG.vua + 100) }}>
      {children}
    </Box>
  )
}
