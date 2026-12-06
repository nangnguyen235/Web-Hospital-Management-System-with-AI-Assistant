import ArrowForwardRoundedIcon from '@mui/icons-material/ArrowForwardRounded'
import CreditCardRoundedIcon from '@mui/icons-material/CreditCardRounded'
import ExpandMoreRoundedIcon from '@mui/icons-material/ExpandMoreRounded'
import HowToRegRoundedIcon from '@mui/icons-material/HowToRegRounded'
import LocalHospitalRoundedIcon from '@mui/icons-material/LocalHospitalRounded'
import MedicalServicesRoundedIcon from '@mui/icons-material/MedicalServicesRounded'
import NotificationsActiveRoundedIcon from '@mui/icons-material/NotificationsActiveRounded'
import PersonSearchRoundedIcon from '@mui/icons-material/PersonSearchRounded'
import ScheduleRoundedIcon from '@mui/icons-material/ScheduleRounded'
import ScienceRoundedIcon from '@mui/icons-material/ScienceRounded'
import SmartToyRoundedIcon from '@mui/icons-material/SmartToyRounded'
import VerifiedUserRoundedIcon from '@mui/icons-material/VerifiedUserRounded'
import Accordion from '@mui/material/Accordion'
import AccordionDetails from '@mui/material/AccordionDetails'
import AccordionSummary from '@mui/material/AccordionSummary'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CardActionArea from '@mui/material/CardActionArea'
import Container from '@mui/material/Container'
import Grid from '@mui/material/Grid'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import { alpha } from '@mui/material/styles'
import Typography from '@mui/material/Typography'
import { useEffect, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import HienDan from '../../components/General/HienDan'
import SoDem from '../../components/General/SoDem'
import { BRAND } from '../../config/brand'
import { danhMucApi, type Khoa } from '../../services/danhMuc'
import { thongKeApi, type ThongKeTrangChu } from '../../services/thongKe'
import { CHUYEN_DONG, GRADIENT, hoatCanh, KHI_HOVER, MAU } from '../../theme'

const DICH_VU: { icon: ReactNode; tieuDe: string; moTa: string }[] = [
  { icon: <MedicalServicesRoundedIcon />, tieuDe: 'Đặt khám trực tuyến', moTa: 'Chọn chuyên khoa, bác sĩ, khung giờ và thanh toán VNPAY ngay trên web.' },
  { icon: <SmartToyRoundedIcon />, tieuDe: 'Trợ lý AI', moTa: 'Mô tả triệu chứng để được gợi ý chuyên khoa phù hợp và đặt khám trong khung chat.' },
  { icon: <ScienceRoundedIcon />, tieuDe: 'Kết quả xét nghiệm', moTa: 'Thanh toán và xem kết quả, ảnh X-quang trực tuyến, không phải chờ lấy giấy.' },
]

const QUY_TRINH: { icon: ReactNode; tieuDe: string; moTa: string }[] = [
  { icon: <HowToRegRoundedIcon />, tieuDe: 'Chọn hồ sơ', moTa: 'Đăng nhập, chọn hồ sơ người đi khám (tối đa 10 hồ sơ mỗi tài khoản).' },
  { icon: <PersonSearchRoundedIcon />, tieuDe: 'Chọn bác sĩ, giờ khám', moTa: 'Chọn tối đa 3 chuyên khoa, mỗi chuyên khoa một khung giờ còn chỗ.' },
  { icon: <CreditCardRoundedIcon />, tieuDe: 'Thanh toán VNPAY', moTa: 'Thanh toán trong 15 phút để giữ chỗ, nhận phiếu khám và số thứ tự.' },
  { icon: <LocalHospitalRoundedIcon />, tieuDe: 'Đến khám', moTa: 'Đưa mã phiếu cho điều dưỡng tại phòng khám, chờ gọi số và vào khám.' },
]

const THAC_MAC = [
  { hoi: 'Đặt khám rồi có hủy hoặc hoàn tiền được không?', dap: 'Không. Phiếu đã thanh toán không hủy và không hoàn tiền, vui lòng kiểm tra kỹ trước khi thanh toán.' },
  { hoi: 'Sau khi chọn giờ tôi có bao lâu để thanh toán?', dap: 'Hệ thống giữ chỗ 15 phút. Quá thời gian, chỗ được nhả cho người khác.' },
  { hoi: 'Tôi quên mật khẩu thì làm sao?', dap: 'Chọn "Quên mật khẩu", nhập email để nhận mã OTP 6 số (hiệu lực 5 phút) rồi đặt mật khẩu mới.' },
  { hoi: 'Tôi không đặt trước, đến thẳng bệnh viện được không?', dap: 'Được. Điều dưỡng tại quầy sẽ tạo hồ sơ, chọn lịch khám hôm nay và hiện mã QR VNPAY để bạn thanh toán.' },
]

const CAM_KET: { icon: ReactNode; nhan: string }[] = [
  { icon: <VerifiedUserRoundedIcon />, nhan: 'Thanh toán VNPAY an toàn' },
  { icon: <ScheduleRoundedIcon />, nhan: 'Giữ chỗ 15 phút' },
  { icon: <NotificationsActiveRoundedIcon />, nhan: 'Báo khi đến lượt khám' },
]

function TieuDeMuc({ id, tieuDe, phu }: { id?: string; tieuDe: string; phu?: string }) {
  return (
    <Box id={id} sx={{ textAlign: 'center', mb: 5, scrollMarginTop: 110 }}>
      <HienDan>
        <Typography variant="h4" component="h2" sx={{ fontWeight: 700, color: MAU.chinh, textTransform: 'uppercase', fontSize: { xs: 26, md: 34 } }}>
          {tieuDe}
        </Typography>
        <Box aria-hidden sx={{ width: 64, height: 4, mx: 'auto', mt: 1.5, borderRadius: 2, background: GRADIENT.dangNhap }} />
        {phu && <Typography sx={{ mt: 1.5, color: 'text.secondary' }}>{phu}</Typography>}
      </HienDan>
    </Box>
  )
}

/** Trang chủ (frontend.md mục 5): hero, giới thiệu, số liệu, quy trình, chuyên khoa, thắc mắc. */
export default function TrangChuPage() {
  const navigate = useNavigate()
  const [khoa, setKhoa] = useState<Khoa[]>([])
  const [soLieu, setSoLieu] = useState<ThongKeTrangChu | null>(null)

  useEffect(() => {
    let huy = false
    danhMucApi.khoaCongKhai().then((ds) => !huy && setKhoa(ds)).catch(() => undefined)
    thongKeApi.trangChu().then((tk) => !huy && setSoLieu(tk)).catch(() => undefined)
    return () => {
      huy = true
    }
  }, [])

  return (
    <>
      {/* Hero kiểu TheDuck: nền gradient xanh, chữ in hoa lớn ở giữa; nội dung hiện so le khi vào trang */}
      <Box
        sx={{
          position: 'relative',
          overflow: 'hidden',
          minHeight: { xs: 500, md: 620 },
          display: 'grid',
          placeItems: 'center',
          textAlign: 'center',
          color: '#fff',
          px: 2,
          pb: { xs: 8, md: 10 },
          background: `radial-gradient(circle at 20% 30%, rgba(255,255,255,0.18) 0, transparent 40%), radial-gradient(circle at 80% 70%, rgba(255,255,255,0.12) 0, transparent 45%), ${GRADIENT.hero}`,
        }}
      >
        {/* Vòng tròn trang trí tĩnh */}
        <Box aria-hidden sx={{ position: 'absolute', width: 520, height: 520, borderRadius: '50%', border: '1px solid rgba(255,255,255,0.18)', top: -200, left: -160 }} />
        <Box aria-hidden sx={{ position: 'absolute', width: 340, height: 340, borderRadius: '50%', bgcolor: 'rgba(255,255,255,0.08)', bottom: -120, right: -80 }} />

        <Box sx={{ position: 'relative', maxWidth: 840 }}>
          <Typography
            component="h1"
            sx={{ fontSize: { xs: 34, md: 60 }, fontWeight: 400, lineHeight: 1.15, textTransform: 'uppercase', animation: hoatCanh('hienLen', 600) }}
          >
            Đặt khám trực tuyến
            <br />
            <Box component="span" sx={{ fontWeight: 700 }}>
              không còn xếp hàng
            </Box>
          </Typography>
          <Typography sx={{ mt: 3, fontSize: { xs: 16, md: 20 }, opacity: 0.95, animation: hoatCanh('hienLen', 600, 150) }}>
            {BRAND.tenDayDu} — {BRAND.khauHieu}. Chọn bác sĩ, thanh toán VNPAY, theo dõi số thứ tự ngay trên điện thoại.
          </Typography>
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            sx={{ mt: 4, justifyContent: 'center', animation: hoatCanh('hienLen', 600, 300) }}
          >
            <Button
              size="large"
              variant="contained"
              endIcon={<ArrowForwardRoundedIcon />}
              onClick={() => navigate('/dat-kham/chon-ho-so')}
              sx={{
                background: GRADIENT.dangNhap,
                px: 4,
                py: 1.5,
                fontWeight: 700,
                boxShadow: 4,
                '& .MuiButton-endIcon': { transition: `transform ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}` },
                [KHI_HOVER]: { '&:hover .MuiButton-endIcon': { transform: 'translateX(4px)' } },
              }}
            >
              Đặt khám ngay
            </Button>
            <Button
              size="large"
              variant="outlined"
              startIcon={<SmartToyRoundedIcon />}
              onClick={() => navigate('/tro-ly')}
              sx={{
                color: '#fff',
                borderColor: 'rgba(255,255,255,0.8)',
                px: 4,
                py: 1.5,
                fontWeight: 700,
                [KHI_HOVER]: { '&:hover': { borderColor: '#fff', bgcolor: 'rgba(255,255,255,0.12)' } },
              }}
            >
              Hỏi trợ lý TheHos
            </Button>
          </Stack>
          {/* Cam kết ngắn — tạo tin cậy ngay dưới nút chính */}
          <Stack
            direction="row"
            sx={{ mt: 5, justifyContent: 'center', flexWrap: 'wrap', gap: 1.5, animation: hoatCanh('hienRa', 600, 500) }}
          >
            {CAM_KET.map((c) => (
              <Box
                key={c.nhan}
                sx={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 1,
                  px: 2,
                  py: 0.75,
                  borderRadius: 999,
                  bgcolor: 'rgba(255,255,255,0.16)',
                  border: '1px solid rgba(255,255,255,0.28)',
                  fontSize: 14,
                  '& svg': { fontSize: 18 },
                }}
              >
                {c.icon}
                {c.nhan}
              </Box>
            ))}
          </Stack>
        </Box>

        {/* Sóng chuyển mượt xuống phần dưới */}
        <Box
          component="svg"
          aria-hidden
          viewBox="0 0 1440 80"
          preserveAspectRatio="none"
          sx={{ position: 'absolute', bottom: -1, left: 0, width: '100%', height: { xs: 40, md: 80 }, display: 'block' }}
        >
          <path d="M0,48 C240,88 480,8 720,32 C960,56 1200,80 1440,40 L1440,80 L0,80 Z" fill={MAU.nen} />
        </Box>
      </Box>

      {/* Giới thiệu */}
      <Container maxWidth="lg" sx={{ py: 8 }}>
        <TieuDeMuc id="gioi-thieu" tieuDe={`Vì sao chọn ${BRAND.ten}`} phu="Mọi bước khám ngoại trú đều đi qua hệ thống, không phải chờ đợi" />
        <Grid container spacing={3}>
          {DICH_VU.map((d, i) => (
            <Grid key={d.tieuDe} size={{ xs: 12, md: 4 }}>
              <HienDan tre={i * 100} caoDay>
                <Paper
                  elevation={2}
                  sx={{
                    p: 4,
                    height: '100%',
                    textAlign: 'center',
                    '& .bieu-tuong': { transition: `transform ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}` },
                    [KHI_HOVER]: {
                      '&:hover': { transform: 'translateY(-6px)', boxShadow: 8 },
                      '&:hover .bieu-tuong': { transform: 'scale(1.1) rotate(-6deg)' },
                    },
                  }}
                >
                  <Box
                    className="bieu-tuong"
                    sx={{ width: 64, height: 64, borderRadius: '50%', mx: 'auto', mb: 2, display: 'grid', placeItems: 'center', color: '#fff', background: GRADIENT.dauThe, '& svg': { fontSize: 34 } }}
                  >
                    {d.icon}
                  </Box>
                  <Typography variant="h6" sx={{ fontWeight: 700, mb: 1 }}>
                    {d.tieuDe}
                  </Typography>
                  <Typography color="text.secondary">{d.moTa}</Typography>
                </Paper>
              </HienDan>
            </Grid>
          ))}
        </Grid>

        {/* Số liệu công khai (BR-25) — đếm lên khi có dữ liệu */}
        <Grid container spacing={3} sx={{ mt: 4 }}>
          {[
            { nhan: 'Bác sĩ', so: soLieu?.soBacSi, icon: <PersonSearchRoundedIcon /> },
            { nhan: 'Chuyên khoa', so: soLieu?.soKhoa, icon: <LocalHospitalRoundedIcon /> },
            { nhan: 'Lượt khám', so: soLieu?.soLuotKham, icon: <HowToRegRoundedIcon /> },
          ].map((s, i) => (
            <Grid key={s.nhan} size={{ xs: 12, sm: 4 }}>
              <HienDan tre={i * 100}>
                <Box
                  sx={{
                    position: 'relative',
                    overflow: 'hidden',
                    textAlign: 'center',
                    py: 3.5,
                    borderRadius: 3,
                    bgcolor: '#fff',
                    border: '1px solid',
                    borderColor: alpha(MAU.chinh, 0.08),
                    '&::before': { content: '""', position: 'absolute', inset: '0 0 auto 0', height: 4, background: GRADIENT.dauThe },
                  }}
                >
                  <Box sx={{ color: MAU.xanhSang, '& svg': { fontSize: 30 } }}>{s.icon}</Box>
                  <Typography sx={{ fontSize: 44, fontWeight: 700, color: MAU.chinh, lineHeight: 1.2, fontVariantNumeric: 'tabular-nums' }}>
                    <SoDem giaTri={s.so} />
                  </Typography>
                  <Typography sx={{ fontWeight: 500, color: 'text.secondary' }}>{s.nhan}</Typography>
                </Box>
              </HienDan>
            </Grid>
          ))}
        </Grid>
      </Container>

      {/* Quy trình — các bước nối bằng đường đứt trên màn hình rộng */}
      <Box sx={{ bgcolor: MAU.nenDatKham, py: 8 }}>
        <Container maxWidth="lg">
          <TieuDeMuc id="quy-trinh" tieuDe="Quy trình đặt khám" phu="4 bước đơn giản" />
          <Grid
            container
            spacing={3}
            sx={{
              position: 'relative',
              '&::before': {
                content: '""',
                display: { xs: 'none', md: 'block' },
                position: 'absolute',
                top: 52,
                left: '12%',
                right: '12%',
                borderTop: `2px dashed ${MAU.xanhNhat}`,
              },
            }}
          >
            {QUY_TRINH.map((b, i) => (
              <Grid key={b.tieuDe} size={{ xs: 12, sm: 6, md: 3 }} sx={{ position: 'relative' }}>
                <HienDan tre={i * 120} caoDay>
                  <Paper
                    elevation={0}
                    sx={{
                      p: 3,
                      height: '100%',
                      textAlign: 'center',
                      [KHI_HOVER]: { '&:hover': { boxShadow: 4, transform: 'translateY(-4px)' } },
                    }}
                  >
                    <Box
                      sx={{
                        width: 56,
                        height: 56,
                        mx: 'auto',
                        mb: 2,
                        borderRadius: '50%',
                        display: 'grid',
                        placeItems: 'center',
                        color: '#fff',
                        background: GRADIENT.dangNhap,
                        boxShadow: `0 0 0 6px ${MAU.nenDatKham}`,
                        '& svg': { fontSize: 28 },
                      }}
                    >
                      {b.icon}
                    </Box>
                    <Typography variant="overline" sx={{ color: MAU.xanhSang, fontWeight: 700, letterSpacing: 1.5 }}>
                      Bước {i + 1}
                    </Typography>
                    <Typography variant="h6" sx={{ fontWeight: 700, mb: 1 }}>
                      {b.tieuDe}
                    </Typography>
                    <Typography color="text.secondary">{b.moTa}</Typography>
                  </Paper>
                </HienDan>
              </Grid>
            ))}
          </Grid>
        </Container>
      </Box>

      {/* Chuyên khoa từ API — bấm để tìm bác sĩ */}
      <Container maxWidth="lg" sx={{ py: 8 }}>
        <TieuDeMuc tieuDe="Chuyên khoa" phu="Chọn chuyên khoa phù hợp với triệu chứng của bạn" />
        {khoa.length === 0 ? (
          <Typography sx={{ textAlign: 'center', color: 'text.secondary' }}>Chưa có chuyên khoa nào.</Typography>
        ) : (
          <Grid container spacing={2}>
            {khoa.map((k, i) => (
              <Grid key={k.id} size={{ xs: 12, sm: 6, md: 4 }}>
                <HienDan tre={Math.min(i, 8) * 60} caoDay>
                  <Paper
                    variant="outlined"
                    sx={{
                      height: '100%',
                      overflow: 'hidden',
                      [KHI_HOVER]: { '&:hover': { borderColor: 'secondary.main', boxShadow: 4, transform: 'translateY(-3px)' } },
                    }}
                  >
                    <CardActionArea
                      onClick={() => navigate('/tim-bac-si')}
                      sx={{ p: 2.5, height: '100%', display: 'flex', gap: 2, alignItems: 'flex-start', justifyContent: 'flex-start' }}
                    >
                      <Box sx={{ p: 1, borderRadius: 2, display: 'grid', bgcolor: alpha(MAU.xanhSang, 0.12), color: 'secondary.main' }}>
                        <LocalHospitalRoundedIcon />
                      </Box>
                      <Box>
                        <Typography sx={{ fontWeight: 700 }}>{k.tenKhoa}</Typography>
                        {k.moTa && <Typography variant="body2" color="text.secondary">{k.moTa}</Typography>}
                      </Box>
                    </CardActionArea>
                  </Paper>
                </HienDan>
              </Grid>
            ))}
          </Grid>
        )}
      </Container>

      {/* Thắc mắc */}
      <Box sx={{ bgcolor: '#fff', py: 8 }}>
        <Container maxWidth="md">
          <TieuDeMuc id="thac-mac" tieuDe="Thắc mắc thường gặp" />
          {THAC_MAC.map((t, i) => (
            <HienDan key={t.hoi} tre={i * 80}>
              <Accordion
                disableGutters
                elevation={0}
                sx={{
                  border: '1px solid',
                  borderColor: 'divider',
                  mb: 1.5,
                  '&:before': { display: 'none' },
                  '&.Mui-expanded': { borderColor: alpha(MAU.chinh, 0.3), boxShadow: 2 },
                }}
              >
                <AccordionSummary expandIcon={<ExpandMoreRoundedIcon />}>
                  <Typography sx={{ fontWeight: 600 }}>{t.hoi}</Typography>
                </AccordionSummary>
                <AccordionDetails>
                  <Typography color="text.secondary">{t.dap}</Typography>
                </AccordionDetails>
              </Accordion>
            </HienDan>
          ))}
        </Container>
      </Box>
    </>
  )
}
