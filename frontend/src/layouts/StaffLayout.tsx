import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Divider from '@mui/material/Divider'
import List from '@mui/material/List'
import ListItemText from '@mui/material/ListItemText'
import { alpha } from '@mui/material/styles'
import Typography from '@mui/material/Typography'
import { useNavigate } from 'react-router-dom'
import { TEN_VAI_TRO } from '../auth/jwt'
import { useAuth } from '../auth/useAuth'
import { AnhCuaToi } from '../components/General/DoiAnhDaiDien'
import Logo from '../components/General/Logo'
import { BRAND } from '../config/brand'
import { MENU_BAC_SI, MENU_DIEU_DUONG } from '../routes/menu'
import { KHI_HOVER, MAU } from '../theme'
import KhungQuanTri, { MucMenu } from './KhungQuanTri'

/** Khu vực bác sĩ/điều dưỡng kiểu TheDuck: sidebar trắng, khối tên + nút Đăng xuất đỏ, thanh trên "Phòng – Khoa". */
export default function StaffLayout() {
  const { thongTin, hoTen, dangXuat } = useAuth()
  const navigate = useNavigate()
  const laBacSi = thongTin?.vaiTro === 'BAC_SI'
  const menu = (laBacSi ? MENU_BAC_SI : MENU_DIEU_DUONG).filter((m) => !m.chiTruongKhoa || thongTin?.laTruongKhoa)
  const tenVaiTro = thongTin ? TEN_VAI_TRO[thongTin.vaiTro] : ''

  return (
    <KhungQuanTri
      sidebar={(chon) => (
        <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', bgcolor: '#fff', borderRight: '1px solid', borderColor: 'divider' }}>
          <Box sx={{ py: 3, textAlign: 'center' }}>
            <Logo coChu={32} />
          </Box>
          <Typography sx={{ px: 3, pb: 1, fontWeight: 700, fontSize: 20, textTransform: 'uppercase' }}>
            {tenVaiTro}
            {thongTin?.laTruongKhoa ? (laBacSi ? ' · Trưởng khoa' : ' · Trưởng') : ''}
          </Typography>
          <List sx={{ flex: 1 }}>
            {menu.map((m) => (
              <MucMenu
                key={m.toi}
                toi={m.toi}
                chon={chon}
                mauVach="primary.main"
                sx={{
                  px: 2.5,
                  '&.Mui-selected, &.Mui-selected:hover': { bgcolor: alpha(MAU.chinh, 0.08), color: 'primary.main', fontWeight: 600 },
                  [KHI_HOVER]: { '&:hover': { pl: 3 } },
                }}
              >
                <ListItemText primary={m.nhan} />
              </MucMenu>
            ))}
          </List>
          <Divider />
          <Box sx={{ p: 2.5 }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 2 }}>
              <AnhCuaToi chu={hoTen?.charAt(0) ?? '?'} kichThuoc={44} />
              <Box>
                <Typography variant="body2" color="text.secondary">
                  {tenVaiTro}
                </Typography>
                <Typography sx={{ fontWeight: 600 }}>{hoTen}</Typography>
              </Box>
            </Box>
            <Button
              fullWidth
              variant="contained"
              color="error"
              endIcon={<LogoutRoundedIcon />}
              onClick={() => {
                dangXuat()
                navigate('/')
              }}
            >
              Đăng xuất
            </Button>
          </Box>
        </Box>
      )}
      sxThanhTren={{ px: { xs: 2, md: 4 }, py: 2, bgcolor: alpha('#fff', 0.88) }}
      sxNoiDung={{ px: { xs: 2, md: 5 }, py: 4 }}
      thanhTren={
        <>
          <MeetingRoomRoundedIcon color="primary" />
          {/* Phòng làm việc chọn trong từng trang (BR-08: không chặn theo phân công) */}
          <Typography variant="h6" sx={{ fontWeight: 500 }}>
            {BRAND.tenDayDu} · {new Date().toLocaleDateString('vi-VN', { weekday: 'long', day: '2-digit', month: '2-digit', year: 'numeric' })}
          </Typography>
        </>
      }
    />
  )
}
