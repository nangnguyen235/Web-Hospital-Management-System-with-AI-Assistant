import ArrowForwardRoundedIcon from '@mui/icons-material/ArrowForwardRounded'
import CreditCardRoundedIcon from '@mui/icons-material/CreditCardRounded'
import ExpandMoreRoundedIcon from '@mui/icons-material/ExpandMoreRounded'
import HowToRegRoundedIcon from '@mui/icons-material/HowToRegRounded'
import LocalHospitalRoundedIcon from '@mui/icons-material/LocalHospitalRounded'
import ChildCareRoundedIcon from '@mui/icons-material/ChildCareRounded'
import HealingRoundedIcon from '@mui/icons-material/HealingRounded'
import FaceRoundedIcon from '@mui/icons-material/FaceRounded'
import HearingRoundedIcon from '@mui/icons-material/HearingRounded'
import VisibilityRoundedIcon from '@mui/icons-material/VisibilityRounded'
import PsychologyRoundedIcon from '@mui/icons-material/PsychologyRounded'
import PregnantWomanRoundedIcon from '@mui/icons-material/PregnantWomanRounded'
import MedicalServicesRoundedIcon from '@mui/icons-material/MedicalServicesRounded'
import SvgIcon from '@mui/material/SvgIcon'
import PersonSearchRoundedIcon from '@mui/icons-material/PersonSearchRounded'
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
import MonitorHeartRoundedIcon from '@mui/icons-material/MonitorHeartRounded'
import AutoAwesomeRoundedIcon from '@mui/icons-material/AutoAwesomeRounded'
import { danhMucApi, type Khoa } from '../../services/danhMuc'
import { thongKeApi, type ThongKeTrangChu } from '../../services/thongKe'
import { GRADIENT, hoatCanh, KHI_HOVER, MAU } from '../../theme'

const KHOA: Record<string, [ReactNode, string]> = {
  'Da liễu': [<FaceRoundedIcon />, '#A54F32'],
  'Mắt': [<VisibilityRoundedIcon />, '#2168A7'],
  'Ngoại tổng quát': [<HealingRoundedIcon />, MAU.chinh],
  'Nội tổng quát': [<MedicalServicesRoundedIcon />, MAU.xanh],
  'Nhi': [<ChildCareRoundedIcon />, '#99600B'],
  'Sản phụ khoa': [<PregnantWomanRoundedIcon />, '#AF4071'],
  'Tai Mũi Họng': [<HearingRoundedIcon />, MAU.chinh],
  'Tim mạch': [<MonitorHeartRoundedIcon />, '#B8384C'],
  'Thần kinh': [<PsychologyRoundedIcon />, '#6957A8'],
  'Răng Hàm Mặt': [<SvgIcon><path d="M4 4Q6 1 12 3Q18 1 20 4C23 8 19 12 19 15Q18 22 16 22C13 22 15 14 12 14S11 22 8 22Q6 22 5 15C5 12 1 8 4 4" /></SvgIcon>, '#1571A1'],
}

function BieuTuongKhoa({ ten }: { ten: string }) {
  const [icon, mau] = KHOA[ten] ?? [<LocalHospitalRoundedIcon />, MAU.chinh]
  return <Box sx={{ p: 1.5, borderRadius: 2, display: 'grid', bgcolor: alpha(mau, 0.1), color: mau }}>{icon}</Box>
}

const DICH_VU = [
  ['Đặt lịch khám', 'Chọn ngày và giờ', '/dat-kham/chon-ho-so', '0% 0%'],
  ['Tìm bác sĩ', 'Theo chuyên khoa', '/tim-bac-si', '100% 0%'],
  ['Phiếu khám', 'Xem số thứ tự', '/tai-khoan/phieu-kham', '0% 100%'],
  ['Xét nghiệm', 'Tra cứu kết quả', '/tai-khoan/xet-nghiem', '100% 100%'],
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

function TieuDeMuc({ id, tieuDe, phu }: { id?: string; tieuDe: string; phu?: string }) {
  return (
    <Box id={id} sx={{ textAlign: 'center', mb: 5, scrollMarginTop: 110 }}>
      <HienDan>
        <Typography variant="h4" component="h2" sx={{ fontWeight: 700, color: MAU.chu, fontSize: { xs: 26, md: 34 } }}>
          {tieuDe}
        </Typography>
        <Box aria-hidden sx={{ width: 48, height: 4, mx: 'auto', mt: 1.5, borderRadius: 2, bgcolor: '#F3B64E' }} />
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
    <Box sx={{ bgcolor: 'white' }}>
      <Box component="section" sx={{ position: 'relative', bgcolor: '#E6F7F3', isolation: 'isolate' }}>
        <Container maxWidth="lg" sx={{ pt: { xs: 4, md: 9, lg: 10 }, pb: { md: 16 }, textAlign: { xs: 'center', md: 'left' } }}>
          <Box sx={{ animation: hoatCanh('hienLen'), maxWidth: { xs: 550, md: '48%', lg: '53%' }, mx: { xs: 'auto', md: 0 } }}>
            <Box sx={{ display: 'inline-flex', alignItems: 'center', gap: 1, color: 'primary.main', fontWeight: 700, fontSize: 13, letterSpacing: '0.12em' }}>
              <MonitorHeartRoundedIcon /> THEHOS HOSPITAL
            </Box>
            <Typography component="h1" sx={{
              fontSize: { xs: 'clamp(32px, 8.8vw, 52px)', md: 'clamp(48px, 5vw, 68px)' },
              fontWeight: 800, lineHeight: 1.18, letterSpacing: '-0.05em', mt: 2,
            }}>
              Đặt lịch khám<br />
              <Box component="span" sx={{ color: 'primary.main' }}>
                cho cả <Box component="span" sx={{ position: 'relative', whiteSpace: 'nowrap' }}>gia đình
                  <svg aria-hidden="true" viewBox="0 0 256 18" style={{ position: 'absolute', width: '100%', left: 0, bottom: '-10%' }}>
                    <path d="M3 14 Q99 -10 250 10 Q258 11 251 15 Q116 5 5 18 Z" fill="#F8B542" />
                  </svg>
                </Box>
              </Box>
            </Typography>
            <Typography sx={{ color: 'text.secondary', fontSize: { xs: 15, md: 18 }, mt: 3.5, maxWidth: 490, lineHeight: 1.75, mx: { xs: 'auto', md: 0 } }}>
              Chọn bác sĩ, đặt giờ khám và tra cứu kết quả cho bạn và người thân ngay trên điện thoại.
            </Typography>
            <Stack direction="row" sx={{ gap: 1.5, mt: 3.5, justifyContent: { xs: 'center', md: 'start' }, flexWrap: 'wrap',
              '& button': { minHeight: { xs: 48, md: 54 }, borderRadius: 9, px: { xs: 2, md: 3 }, fontSize: { xs: 14, md: 16 } } }}>
              <Button variant="contained" endIcon={<ArrowForwardRoundedIcon />} onClick={() => navigate('/dat-kham/chon-ho-so')}>
                Đặt khám ngay
              </Button>
              <Button variant="outlined" startIcon={<AutoAwesomeRoundedIcon />} onClick={() => navigate('/tro-ly')} sx={{ bgcolor: '#ffffffaa' }}>
                Hỏi trợ lý AI
              </Button>
            </Stack>
          </Box>
        </Container>
        <Box component="img" src="/thehos-family.webp" alt="Bác sĩ trò chuyện với bé gái tại phòng khám" fetchPriority="high"
          sx={{
            display: 'block', objectFit: 'cover', objectPosition: '65% 35%', '@media (min-width: 1760px)': { objectFit: 'contain', objectPosition: 'left', maskImage: 'linear-gradient(90deg, transparent, black 270px, black 720px, transparent 900px)' }, zIndex: -1,
            position: { xs: 'relative', md: 'absolute' }, inset: { md: '0 0 0 auto' },
            width: { xs: '100%', md: '60%', xl: 'calc(50% + 145px)' }, height: { xs: 'min(70vw, 410px)', md: '100%' },
            mt: { xs: 1, md: 0 }, maskImage: { xs: 'linear-gradient(transparent, black 20%)', md: 'linear-gradient(90deg, transparent, black 32%)' },
          }} />
      </Box>

      <Container maxWidth="lg" id="gioi-thieu" sx={{ position: 'relative', mt: { xs: -5, md: -7 }, scrollMarginTop: 100 }}>
        <Paper elevation={0} sx={{ display: 'grid', gridTemplateColumns: { xs: 'repeat(2,1fr)', md: 'repeat(4, minmax(0, 1fr))' },
          p: { xs: 1, md: 1.5 }, borderRadius: 3, boxShadow: '0 14px 42px #164E6315, 0 1px 4px #164E6310' }}>
          {DICH_VU.map(([ten, phu, toi, viTri], i) => (
            <CardActionArea key={toi} onClick={() => navigate(toi)} sx={{
              p: { xs: 1, sm: 2, md: 1.5, lg: 2 }, display: 'flex', gap: { xs: 0.5, sm: 1.5 },
              flexDirection: { xs: 'column', sm: 'row' }, textAlign: { xs: 'center', sm: 'left' },
              borderRadius: 2, justifyContent: 'center',
              '&::before': { display: { xs: 'none', md: i ? 'block' : 'none' }, content: '""', position: 'absolute', left: 0, height: '54%', width: '1px', bgcolor: 'divider' },
              [KHI_HOVER]: { '&:hover .service-icon': { transform: 'translateY(-4px)' } },
            }}>
              <Box className="service-icon" aria-hidden sx={{ width: { xs: 54, lg: 72 }, aspectRatio: '1', flexShrink: 0,
                backgroundImage: 'url(/thehos-services.webp)', backgroundSize: '200% 200%', backgroundPosition: viTri,
                transition: 'transform 200ms ease' }} />
              <Box>
                <Typography sx={{ fontWeight: 700, fontSize: { xs: 15, lg: 18 } }}>{ten}</Typography>
                <Typography sx={{ color: 'text.secondary', fontSize: { xs: 12, sm: 13, lg: 14 } }}>{phu}</Typography>
              </Box>
            </CardActionArea>
          ))}
        </Paper>
      </Container>

      {/* Chuyên khoa từ API — bấm để tìm bác sĩ */}
      <Container maxWidth="lg" sx={{ py: 8 }}>
        <TieuDeMuc id="chuyen-khoa" tieuDe="Khám theo chuyên khoa" />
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
                      onClick={() => navigate(`/tim-bac-si?khoaId=${k.id}`)}
                      sx={{ p: 2.5, height: '100%', display: 'flex', gap: 2, alignItems: 'flex-start', justifyContent: 'flex-start' }}
                    >
                      <BieuTuongKhoa ten={k.tenKhoa} />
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

      <Box sx={{ bgcolor: MAU.xanhDam, color: 'white' }}>
        <Container maxWidth="lg" sx={{ display: 'flex', justifyContent: 'space-evenly', py: 5 }}>
          {[
            { nhan: 'Bác sĩ', so: soLieu?.soBacSi },
            { nhan: 'Chuyên khoa', so: soLieu?.soKhoa },
            { nhan: 'Lượt khám', so: soLieu?.soLuotKham },
          ].map(({ nhan, so }) => (
            <Box key={nhan} sx={{ textAlign: 'center', flex: 1, '& + &': { borderLeft: '1px solid #ffffff38' } }}>
              <Typography variant="h4" sx={{ color: MAU.xanhNhat }}><SoDem giaTri={so} /></Typography>
              <Typography sx={{ fontSize: { xs: 13, sm: 16 } }}>{nhan}</Typography>
            </Box>
          ))}
        </Container>
      </Box>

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
    </Box>
  )
}
