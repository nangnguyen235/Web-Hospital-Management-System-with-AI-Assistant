import AccountCircleRoundedIcon from '@mui/icons-material/AccountCircleRounded'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import MenuRoundedIcon from '@mui/icons-material/MenuRounded'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Divider from '@mui/material/Divider'
import Drawer from '@mui/material/Drawer'
import IconButton from '@mui/material/IconButton'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import Menu from '@mui/material/Menu'
import MenuItem from '@mui/material/MenuItem'
import { alpha } from '@mui/material/styles'
import Toolbar from '@mui/material/Toolbar'
import useScrollTrigger from '@mui/material/useScrollTrigger'
import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { MENU_TAI_KHOAN } from '../../routes/menu'
import { CHUYEN_DONG, GRADIENT, KHI_HOVER, MAU } from '../../theme'
import Logo from './Logo'

const MENU_CHINH = [
  { nhan: 'Trang chủ', toi: '/' },
  { nhan: 'Chuyên khoa', toi: '/#chuyen-khoa' },
  { nhan: 'Tìm bác sĩ', toi: '/tim-bac-si' },
  { nhan: 'Hướng dẫn', toi: '/#quy-trinh' },
  { nhan: 'Hỏi đáp', toi: '/#thac-mac' },
  { nhan: 'Liên hệ', toi: '/#lien-he' },
]

export default function NavBar() {
  const { thongTin, hoTen, dangXuat } = useAuth()
  const navigate = useNavigate()
  const { pathname, hash } = useLocation()
  const daCuon = useScrollTrigger({ disableHysteresis: true, threshold: 12 })
  const [anchor, setAnchor] = useState<HTMLElement | null>(null)
  const [moDrawer, setMoDrawer] = useState(false)
  const menuVaiTro = thongTin ? MENU_TAI_KHOAN[thongTin.vaiTro] : []

  const di = (toi: string) => {
    setAnchor(null)
    setMoDrawer(false)
    navigate(toi)
  }
  const thoat = () => {
    dangXuat()
    di('/')
  }

  const dangXem = (toi: string) => (toi === '/' ? pathname === '/' && !hash : `${pathname}${hash}` === toi)

  return (
    <AppBar
      position="sticky"
      color="inherit"
      elevation={0}
      sx={{
        bgcolor: alpha('#fff', daCuon ? 0.9 : 1),
        backdropFilter: daCuon ? 'blur(10px)' : 'none',
        borderBottom: '1px solid',
        borderColor: daCuon ? 'transparent' : 'divider',
        boxShadow: daCuon ? 3 : 'none',
        transition: `box-shadow ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}, background-color ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}`,
      }}
    >
      <Container maxWidth="lg">
        <Toolbar
          disableGutters
          sx={{
            minHeight: { xs: 68, md: 80 },
            gap: { xs: 0.5, md: 1.5 },
            '@media (max-width: 359px)': { '& > a': { zoom: 0.8 }, '& .MuiButton-startIcon': { display: 'none' } },
          }}
        >
          <Logo coChu={30} />
          <Box component="nav" aria-label="Menu chính" sx={{ flex: 1, display: { xs: 'none', md: 'flex' }, justifyContent: 'center', gap: 1 }}>
            {MENU_CHINH.map((m) => (
              <Button
                key={m.toi}
                onClick={() => di(m.toi)}
                aria-current={dangXem(m.toi) ? 'page' : undefined}
                sx={{
                  position: 'relative',
                  color: dangXem(m.toi) ? MAU.chinh : MAU.chu,
                  fontSize: { md: 14, lg: 15 },
                  whiteSpace: 'nowrap',
                  fontWeight: 500,
                  textTransform: 'none',
                  // Gạch chân trượt ra từ giữa khi rê chuột hoặc đang ở mục đó
                  '&::after': {
                    content: '""',
                    position: 'absolute',
                    left: 12,
                    right: 12,
                    bottom: 4,
                    height: 2,
                    borderRadius: 1,
                    background: GRADIENT.dangNhap,
                    transform: 'scaleX(0)',
                    transition: `transform ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}`,
                  },
                  '&[aria-current="page"]::after': { transform: 'scaleX(1)' },
                  [KHI_HOVER]: { '&:hover': { bgcolor: 'transparent' }, '&:hover::after': { transform: 'scaleX(1)' } },
                }}
              >
                {m.nhan}
              </Button>
            ))}
          </Box>
          <Box sx={{ flex: { xs: 1, md: 'none' } }} />
          {thongTin ? (
            <Button
              variant="outlined"
              startIcon={<AccountCircleRoundedIcon />}
              onClick={(e) => setAnchor(e.currentTarget)}
              sx={{ display: { xs: 'none', md: 'inline-flex' }, maxWidth: { md: 130, lg: 185 }, overflowWrap: 'anywhere' }}
            >
              {hoTen ?? 'Tài khoản'}
            </Button>
          ) : (
            <Button
              variant="contained"
              onClick={() => di('/dang-nhap')}
              startIcon={<AccountCircleRoundedIcon />}
              sx={{ background: GRADIENT.dangNhap, px: { xs: 1.5, sm: 2.5 }, borderRadius: 8, whiteSpace: 'nowrap' }}
            >
              Đăng nhập
            </Button>
          )}
          <IconButton sx={{ display: { md: 'none' }, width: 44, height: 44 }} onClick={() => setMoDrawer(true)} aria-label="Mở menu">
            <MenuRoundedIcon />
          </IconButton>
        </Toolbar>
      </Container>

      <Menu anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)}>
        {menuVaiTro.map((m) => (
          <MenuItem key={m.toi} onClick={() => di(m.toi)}>
            {m.nhan}
          </MenuItem>
        ))}
        <Divider />
        <MenuItem onClick={thoat} sx={{ color: 'error.main' }}>
          <LogoutRoundedIcon fontSize="small" sx={{ mr: 1 }} /> Đăng xuất
        </MenuItem>
      </Menu>

      <Drawer anchor="right" open={moDrawer} onClose={() => setMoDrawer(false)}>
        <Box sx={{ width: 260, pt: 2 }}>
          <List>
            {MENU_CHINH.map((m) => (
              <ListItemButton key={m.toi} onClick={() => di(m.toi)}>
                <ListItemText primary={m.nhan} />
              </ListItemButton>
            ))}
            <Divider sx={{ my: 1 }} />
            {thongTin ? (
              <>
                {menuVaiTro.map((m) => (
                  <ListItemButton key={m.toi} onClick={() => di(m.toi)}>
                    <ListItemText primary={m.nhan} />
                  </ListItemButton>
                ))}
                <ListItemButton onClick={thoat}>
                  <ListItemText primary="Đăng xuất" slotProps={{ primary: { color: 'error' } }} />
                </ListItemButton>
              </>
            ) : (
              <ListItemButton onClick={() => di('/dang-nhap')}>
                <ListItemText primary="Đăng nhập" />
              </ListItemButton>
            )}
          </List>
        </Box>
      </Drawer>
    </AppBar>
  )
}
