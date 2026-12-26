import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { Outlet, useLocation } from 'react-router-dom'
import ChuyenTrang from '../components/General/ChuyenTrang'
import Logo from '../components/General/Logo'
import { hoatCanh } from '../theme'

export default function LogoLayout() {
  const { pathname } = useLocation()
  return (
    <Box sx={{ minHeight: '100dvh', display: 'flex', bgcolor: 'white' }}>
      <Box
        sx={{
          position: 'relative',
          overflow: 'hidden',
          flex: 1, display: { xs: 'none', md: 'flex' },
          alignItems: 'flex-end', p: 6, m: 2.5, borderRadius: 4, color: 'white',
          background: 'linear-gradient(0deg, #083543ee, #08354300 52%), url(/benh-vien/hanh-lang.webp) 38% center / cover',
        }}
      >
        <Box sx={{ maxWidth: 460, animation: hoatCanh('hienRa') }}>
          <Typography variant="h4" sx={{ mb: 2 }}>Chăm sóc sức khỏe cho cả gia đình</Typography>
          <Typography>Quản lý lịch khám, đơn thuốc và kết quả xét nghiệm của bạn và người thân tại TheHos.</Typography>
        </Box>
      </Box>
      <Box sx={{ flex: 1, minWidth: 0, display: 'grid', placeItems: 'center', p: { xs: 2, sm: 4 }, bgcolor: 'white' }}>
        <Box sx={{ width: '100%', minWidth: 0, maxWidth: 440 }}>
          <Box sx={{ textAlign: 'center', mb: 4 }}>
            <Logo coChu={36} />
          </Box>
          <ChuyenTrang khoa={pathname}>
            <Outlet />
          </ChuyenTrang>
        </Box>
      </Box>
    </Box>
  )
}
