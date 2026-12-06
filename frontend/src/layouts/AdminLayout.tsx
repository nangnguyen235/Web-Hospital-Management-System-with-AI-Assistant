import AccountCircleRoundedIcon from '@mui/icons-material/AccountCircleRounded'
import BarChartRoundedIcon from '@mui/icons-material/BarChartRounded'
import CalendarMonthRoundedIcon from '@mui/icons-material/CalendarMonthRounded'
import ElderlyRoundedIcon from '@mui/icons-material/ElderlyRounded'
import LocalHospitalRoundedIcon from '@mui/icons-material/LocalHospitalRounded'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import MedicationRoundedIcon from '@mui/icons-material/MedicationRounded'
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded'
import MedicalServicesRoundedIcon from '@mui/icons-material/MedicalServicesRounded'
import PeopleAltRoundedIcon from '@mui/icons-material/PeopleAltRounded'
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded'
import Box from '@mui/material/Box'
import { alpha } from '@mui/material/styles'
import IconButton from '@mui/material/IconButton'
import List from '@mui/material/List'
import ListItemIcon from '@mui/material/ListItemIcon'
import ListItemText from '@mui/material/ListItemText'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import type { ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import Logo from '../components/General/Logo'
import { BRAND } from '../config/brand'
import { MENU_ADMIN } from '../routes/menu'
import { GRADIENT, KHI_HOVER, MAU } from '../theme'
import KhungQuanTri, { MucMenu } from './KhungQuanTri'

const ICON: Record<string, ReactNode> = {
  '/admin/thong-ke': <BarChartRoundedIcon />,
  '/admin/tai-khoan': <AccountCircleRoundedIcon />,
  '/admin/nhan-vien': <PeopleAltRoundedIcon />,
  '/admin/benh-nhan': <ElderlyRoundedIcon />,
  '/admin/khoa': <LocalHospitalRoundedIcon />,
  '/admin/phong': <MeetingRoomRoundedIcon />,
  '/admin/dich-vu': <MedicalServicesRoundedIcon />,
  '/admin/thuoc': <MedicationRoundedIcon />,
  '/admin/giao-dich': <ReceiptLongRoundedIcon />,
  '/admin/lich-kham': <CalendarMonthRoundedIcon />,
}

/** Trang quản trị kiểu TheDuck: sidebar gradient tối 280 px, nhóm THỐNG KÊ / QUẢN LÝ. */
export default function AdminLayout() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const { hoTen, dangXuat } = useAuth()
  const nhomHienTai = MENU_ADMIN.find((n) => n.muc.some((m) => pathname.startsWith(m.toi)))
  const mucHienTai = nhomHienTai?.muc.find((m) => pathname.startsWith(m.toi))

  return (
    <KhungQuanTri
      sidebar={(chon) => (
        <Box sx={{ height: '100%', background: GRADIENT.sidebarAdmin, color: '#fff', overflowY: 'auto' }}>
          <Box sx={{ py: 3, textAlign: 'center' }}>
            <Logo bienThe="sang" coChu={34} />
          </Box>
          {MENU_ADMIN.map((nhom) => (
            <Box key={nhom.nhom} sx={{ mb: 1 }}>
              <Typography sx={{ px: 3.5, py: 1.5, fontWeight: 700, fontSize: 18 }}>{nhom.nhom}</Typography>
              <List disablePadding>
                {nhom.muc.map((m) => (
                  <MucMenu
                    key={m.toi}
                    toi={m.toi}
                    chon={chon}
                    mauVach={MAU.xanhNhat}
                    sx={{
                      px: 3,
                      py: 1.2,
                      '&.Mui-selected, &.Mui-selected:hover': { bgcolor: 'rgba(255,255,255,0.16)' },
                      [KHI_HOVER]: { '&:hover': { bgcolor: 'rgba(255,255,255,0.08)', pl: 3.5 } },
                    }}
                  >
                    <ListItemIcon sx={{ color: '#fff', minWidth: 42 }}>{ICON[m.toi]}</ListItemIcon>
                    <ListItemText primary={m.nhan} slotProps={{ primary: { sx: { fontWeight: 600, fontSize: 17 } } }} />
                  </MucMenu>
                ))}
              </List>
            </Box>
          ))}
        </Box>
      )}
      sxThanhTren={{ px: { xs: 2, md: 5 }, py: 1.5, bgcolor: alpha(MAU.nen, 0.85) }}
      sxNoiDung={{ px: { xs: 2, md: 6 }, pt: 3, pb: 6 }}
      thanhTren={
        <>
          <Typography variant="body2" color="text.secondary" sx={{ mr: 'auto', display: { xs: 'none', sm: 'block' } }}>
            {nhomHienTai ? `${nhomHienTai.nhom.charAt(0)}${nhomHienTai.nhom.slice(1).toLowerCase()} › ${mucHienTai?.nhan}` : 'Quản trị'}
          </Typography>
          <Typography sx={{ fontWeight: 700 }}>{BRAND.tenDayDu}</Typography>
          <Typography color="text.secondary" sx={{ display: { xs: 'none', sm: 'block' } }}>
            · {hoTen}
          </Typography>
          <Tooltip title="Đăng xuất">
            <IconButton
              onClick={() => {
                dangXuat()
                navigate('/')
              }}
              color="error"
            >
              <LogoutRoundedIcon />
            </IconButton>
          </Tooltip>
        </>
      }
    />
  )
}
