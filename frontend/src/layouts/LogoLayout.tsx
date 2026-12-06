import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { Outlet, useLocation } from 'react-router-dom'
import ChuyenTrang from '../components/General/ChuyenTrang'
import Logo from '../components/General/Logo'
import { GRADIENT, hoatCanh } from '../theme'

/** Trang đăng nhập/đăng ký kiểu TheDuck: chia đôi, trái là ảnh/khẩu hiệu, phải là form. */
export default function LogoLayout() {
  const { pathname } = useLocation()
  return (
    <Box sx={{ minHeight: '100vh', display: 'flex' }}>
      <Box
        sx={{
          position: 'relative',
          overflow: 'hidden',
          flex: 1.3,
          display: { xs: 'none', md: 'flex' },
          flexDirection: 'column',
          justifyContent: 'space-between',
          p: 5,
          color: '#fff',
          background: GRADIENT.hero,
          clipPath: 'polygon(0 0, 100% 0, 92% 100%, 0 100%)',
          // Hai mảng sáng tĩnh tạo chiều sâu (không chuyển động liên tục)
          '&::before, &::after': { content: '""', position: 'absolute', borderRadius: '50%', bgcolor: 'rgba(255,255,255,0.12)' },
          '&::before': { width: 420, height: 420, top: -140, right: -60 },
          '&::after': { width: 260, height: 260, bottom: -80, left: -60 },
        }}
      >
        <Box sx={{ position: 'relative', animation: hoatCanh('hienRa') }}>
          <Logo bienThe="sang" coKhauHieu={false} coChu={30} />
        </Box>
        <Box sx={{ position: 'relative', maxWidth: 460, animation: hoatCanh('truotPhai', 600, 150) }}>
          <Typography sx={{ fontSize: 40, fontStyle: 'italic', fontWeight: 300, lineHeight: 1.3 }}>
            “Đặt khám trước,
            <br />
            đến đúng giờ,
            <br />
            không còn xếp hàng chờ đợi.”
          </Typography>
        </Box>
        <Typography sx={{ position: 'relative', opacity: 0.85, animation: hoatCanh('hienRa', 600, 400) }}>
          Đặt khám trực tuyến · Thanh toán VNPAY · Trợ lý AI
        </Typography>
      </Box>
      <Box sx={{ flex: 1, display: 'grid', placeItems: 'center', p: 3, bgcolor: '#fafbfd' }}>
        <Box sx={{ width: '100%', maxWidth: 440 }}>
          <Box sx={{ textAlign: 'center', mb: 3 }}>
            <Logo coChu={44} />
          </Box>
          <ChuyenTrang khoa={pathname}>
            <Outlet />
          </ChuyenTrang>
        </Box>
      </Box>
    </Box>
  )
}
