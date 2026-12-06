import MenuRoundedIcon from '@mui/icons-material/MenuRounded'
import Box from '@mui/material/Box'
import Drawer from '@mui/material/Drawer'
import IconButton from '@mui/material/IconButton'
import ListItemButton from '@mui/material/ListItemButton'
import type { SxProps, Theme } from '@mui/material/styles'
import { useState, type ReactNode } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import ChuyenTrang from '../components/General/ChuyenTrang'
import { CHUYEN_DONG } from '../theme'

const RONG = 280

/** Gộp sx chung với sx riêng (MUI nhận mảng sx). */
const gop = (chung: SxProps<Theme>, rieng?: SxProps<Theme>): SxProps<Theme> =>
  [chung, ...(Array.isArray(rieng) ? rieng : [rieng])] as SxProps<Theme>

type Props = {
  /** Nội dung sidebar; gọi `chon(duongDan)` để chuyển trang (trên điện thoại tự đóng menu). */
  sidebar: (chon: (toi: string) => void) => ReactNode
  /** Phần thanh trên đứng sau nút mở menu. */
  thanhTren: ReactNode
  /** Style riêng của thanh trên (khoảng cách, màu nền). */
  sxThanhTren?: SxProps<Theme>
  /** Style riêng của vùng nội dung. */
  sxNoiDung?: SxProps<Theme>
}

/**
 * Khung chung của khu quản trị (AdminLayout) và khu nhân viên (StaffLayout): sidebar 280 px cố định trên máy tính,
 * ngăn kéo trên điện thoại, thanh trên dính khi cuộn, nội dung có hiệu ứng chuyển trang.
 */
export default function KhungQuanTri({ sidebar, thanhTren, sxThanhTren, sxNoiDung }: Props) {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [moMobile, setMoMobile] = useState(false)
  const noiDungSidebar = sidebar((toi) => {
    setMoMobile(false)
    navigate(toi)
  })

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: 'background.default' }}>
      <Drawer variant="permanent" sx={{ display: { xs: 'none', md: 'block' }, width: RONG, '& .MuiDrawer-paper': { width: RONG, border: 0 } }}>
        {noiDungSidebar}
      </Drawer>
      <Drawer open={moMobile} onClose={() => setMoMobile(false)} sx={{ display: { md: 'none' }, '& .MuiDrawer-paper': { width: RONG } }}>
        {noiDungSidebar}
      </Drawer>
      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Box
          sx={gop(
            {
              position: 'sticky',
              top: 0,
              zIndex: 'appBar',
              display: 'flex',
              alignItems: 'center',
              gap: 1.5,
              backdropFilter: 'blur(8px)',
              borderBottom: '1px solid',
              borderColor: 'divider',
            },
            sxThanhTren,
          )}
        >
          <IconButton sx={{ display: { md: 'none' } }} onClick={() => setMoMobile(true)} aria-label="Mở menu">
            <MenuRoundedIcon />
          </IconButton>
          {thanhTren}
        </Box>
        <Box sx={sxNoiDung}>
          <ChuyenTrang khoa={pathname}>
            <Outlet />
          </ChuyenTrang>
        </Box>
      </Box>
    </Box>
  )
}

type MucMenuProps = {
  toi: string
  /** Hàm `chon` nhận từ `sidebar` của KhungQuanTri. */
  chon: (toi: string) => void
  /** Màu vạch chỉ mục đang chọn. */
  mauVach: string
  sx?: SxProps<Theme>
  children: ReactNode
}

/** Mục menu sidebar: vạch bên trái co giãn theo chiều dọc khi được chọn. */
export function MucMenu({ toi, chon, mauVach, sx, children }: MucMenuProps) {
  const { pathname } = useLocation()
  return (
    <ListItemButton
      selected={pathname.startsWith(toi)}
      onClick={() => chon(toi)}
      sx={gop(
        {
          position: 'relative',
          mx: 1.5,
          borderRadius: 2,
          '&::before': {
            content: '""',
            position: 'absolute',
            left: 0,
            top: 8,
            bottom: 8,
            width: 4,
            borderRadius: 2,
            bgcolor: mauVach,
            transform: 'scaleY(0)',
            transition: `transform ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}`,
          },
          '&.Mui-selected::before': { transform: 'scaleY(1)' },
        },
        sx,
      )}
    >
      {children}
    </ListItemButton>
  )
}
