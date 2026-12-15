import Box from '@mui/material/Box'
import { Link } from 'react-router-dom'
import { BRAND } from '../../config/brand'

export default function Logo({ bienThe, coChu = 32 }: { bienThe?: 'thuong' | 'sang'; coChu?: number }) {
  return (
    <Box component={Link} to="/" aria-label={BRAND.tenDayDu} sx={{
      display: 'inline-flex', alignItems: 'center', gap: 1, textDecoration: 'none',
      color: bienThe === 'sang' ? 'white' : 'text.primary', fontSize: coChu, fontWeight: 800, lineHeight: 1,
      letterSpacing: '-0.055em',
    }}>
      <img src="/favicon.svg" width={coChu * 1.42} height={coChu * 1.42} alt="" />
      <span>{BRAND.ten}
        <Box component="span" sx={{ display: 'block', mt: 0.5, textAlign: 'center', fontSize: '0.335em', letterSpacing: '0.36em', fontWeight: 700, color: bienThe === 'sang' ? '#94F2E1' : 'primary.main' }}>
          HOSPITAL
        </Box>
      </span>
    </Box>
  )
}
