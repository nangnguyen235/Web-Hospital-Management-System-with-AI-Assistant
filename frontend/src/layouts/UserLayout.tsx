import AddRoundedIcon from '@mui/icons-material/AddRounded'
import Box from '@mui/material/Box'
import Breadcrumbs from '@mui/material/Breadcrumbs'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Grid from '@mui/material/Grid'
import Link from '@mui/material/Link'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import Paper from '@mui/material/Paper'
import { alpha } from '@mui/material/styles'
import Typography from '@mui/material/Typography'
import { Link as RouterLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import ChuyenTrang from '../components/General/ChuyenTrang'
import { AnhCuaToi } from '../components/General/DoiAnhDaiDien'
import { MENU_BENH_NHAN } from '../routes/menu'
import { GRADIENT, KHI_HOVER, MAU } from '../theme'

/** Khu vực bệnh nhân kiểu TheDuck: breadcrumb + sidebar trái (ảnh tài khoản, nút Thêm hồ sơ, danh mục) + nội dung. */
export default function UserLayout() {
  const { hoTen } = useAuth()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const hienTai = MENU_BENH_NHAN.find((m) => pathname.startsWith(m.toi))

  return (
    <Box sx={{ bgcolor: MAU.nenDatKham, py: 4, minHeight: '70vh' }}>
      <Container maxWidth="lg">
        <Breadcrumbs sx={{ mb: 3 }}>
          <Link component={RouterLink} to="/" underline="hover" color="inherit">
            Trang chủ
          </Link>
          <Typography color="primary" sx={{ fontWeight: 500 }}>
            {hienTai?.nhan ?? 'Tài khoản'}
          </Typography>
        </Breadcrumbs>
        <Grid container spacing={3}>
          <Grid size={{ xs: 12, md: 3 }} sx={{ position: { md: 'sticky' }, top: { md: 120 }, alignSelf: 'flex-start' }}>
            <Paper elevation={0} variant="outlined" sx={{ p: 2, mb: 2, display: 'flex', alignItems: 'center', gap: 1.5 }}>
              <AnhCuaToi chu={hoTen?.charAt(0) ?? '?'} kichThuoc={52} />
              <Box sx={{ minWidth: 0 }}>
                <Typography variant="body2" color="text.secondary">
                  Tài khoản
                </Typography>
                <Typography sx={{ fontWeight: 600 }} noWrap>
                  {hoTen}
                </Typography>
              </Box>
            </Paper>
            <Button
              fullWidth
              variant="contained"
              startIcon={<AddRoundedIcon />}
              onClick={() => navigate('/tai-khoan/ho-so')}
              sx={{ background: GRADIENT.nut, py: 1.2, mb: 2, fontWeight: 700 }}
            >
              Thêm hồ sơ
            </Button>
            <Paper elevation={0} variant="outlined" sx={{ overflow: 'hidden' }}>
              <List disablePadding>
                {MENU_BENH_NHAN.map((m) => (
                  <ListItemButton
                    key={m.toi}
                    selected={pathname.startsWith(m.toi)}
                    onClick={() => navigate(m.toi)}
                    sx={{
                      borderLeft: '4px solid transparent',
                      '&.Mui-selected, &.Mui-selected:hover': { bgcolor: alpha(MAU.chinh, 0.07), borderLeftColor: 'primary.main', color: 'primary.main' },
                      [KHI_HOVER]: { '&:hover': { pl: 2.75 } },
                    }}
                  >
                    <ListItemText primary={m.nhan} />
                  </ListItemButton>
                ))}
              </List>
            </Paper>
          </Grid>
          <Grid size={{ xs: 12, md: 9 }}>
            <ChuyenTrang khoa={pathname}>
              <Outlet />
            </ChuyenTrang>
          </Grid>
        </Grid>
      </Container>
    </Box>
  )
}
