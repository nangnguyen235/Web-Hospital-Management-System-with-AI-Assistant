import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import type { ReactNode } from 'react'
import { GRADIENT, hoatCanh } from '../../theme'

export default function PageHeader({ tieuDe, hanhDong }: { tieuDe: string; hanhDong?: ReactNode }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2, mb: 3, flexWrap: 'wrap' }}>
      <Box>
        <Typography variant="h4" sx={{ fontWeight: 700, letterSpacing: '-0.035em', fontSize: { xs: 26, md: 32 } }}>
          {tieuDe}
        </Typography>
        <Box
          aria-hidden
          sx={{ mt: 1, width: 56, height: 4, borderRadius: 2, background: GRADIENT.dangNhap, transformOrigin: 'left', animation: hoatCanh('hienRa', 600, 150) }}
        />
      </Box>
      {hanhDong}
    </Box>
  )
}
