import CallRoundedIcon from '@mui/icons-material/CallRounded'
import CloseRoundedIcon from '@mui/icons-material/CloseRounded'
import RestartAltRoundedIcon from '@mui/icons-material/RestartAltRounded'
import SendRoundedIcon from '@mui/icons-material/SendRounded'
import SmartToyRoundedIcon from '@mui/icons-material/SmartToyRounded'
import Alert from '@mui/material/Alert'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import IconButton from '@mui/material/IconButton'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import MenuItem from '@mui/material/MenuItem'
import { useSnackbar } from 'notistack'
import { isAxiosError } from 'axios'
import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { layThongBaoLoi } from '../../services/api'
import { nguoiDungApi, type HoSo } from '../../services/nguoiDung'
import { troLyAiApi, type GoiYChat, type TheTroLy as KieuThe } from '../../services/troLyAi'
import { CHUYEN_DONG, GRADIENT, hoatCanh, MAU } from '../../theme'
import TheTroLy from './TheTroLy'
import { docHoSoDangChon, nhoHoSoDangChon } from '../../utils/hoSoDangChon'

interface DongChat {
  khoa: string
  laTroLy: boolean
  noiDung: string
  the?: KieuThe[]
  capCuu?: boolean
}

const LOI_CHAO =
  'Bạn có thể hỏi về chuyên khoa, tìm lịch còn chỗ hoặc xem thông tin khám của mình.'

const TAC_VU: { ma: GoiYChat; cau: string }[] = [
  { ma: 'TIM_LICH', cau: 'Tìm lịch khám' }, { ma: 'LICH_CUA_TOI', cau: 'Xem lịch của tôi' },
  { ma: 'XEM_VE', cau: 'Xem vé' }, { ma: 'THANH_TOAN', cau: 'Thanh toán khám' },
  { ma: 'DOI_LICH', cau: 'Đổi lịch' }, { ma: 'HUY_LICH', cau: 'Hủy lịch' },
  { ma: 'GOI_Y_KHOA', cau: 'Tôi nên khám khoa nào' },
]

/** Khung chat trợ lý AI 1 (FR-BN-17, BR-23): câu trả lời kèm thẻ (lịch, thông tin của tôi, theo dõi…). Chỉ BENH_NHAN. */
export default function KhungChatbot({ onDong, trangRieng = false }: { onDong: () => void; trangRieng?: boolean }) {
  const { thongTin } = useAuth()
  const laBenhNhan = thongTin?.vaiTro === 'BENH_NHAN'
  return (
    <Stack sx={{ height: '100%' }}>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', px: 2, py: 1.5, color: '#fff', background: GRADIENT.dangNhap }}>
        <Avatar sx={{ bgcolor: 'rgba(255,255,255,0.2)', width: 36, height: 36 }}>
          <SmartToyRoundedIcon fontSize="small" />
        </Avatar>
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography component={trangRieng ? 'h1' : 'h2'} sx={{ fontWeight: 700, lineHeight: 1.2 }}>Trợ lý sức khỏe TheHos</Typography>
          <Typography variant="caption" sx={{ opacity: 0.9 }}>
            Tư vấn ban đầu · không thay thế bác sĩ
          </Typography>
        </Box>
        {!trangRieng && <IconButton onClick={onDong} aria-label="Đóng trợ lý" sx={{ color: '#fff' }}>
          <CloseRoundedIcon />
        </IconButton>}
      </Stack>
      {laBenhNhan
        ? <HoiChoHoSo key={thongTin.taiKhoanId} onDong={onDong} />
        : <MoiDangNhap daDangNhap={!!thongTin} onDong={onDong} />}
    </Stack>
  )
}

function MoiDangNhap({ daDangNhap, onDong }: { daDangNhap: boolean; onDong: () => void }) {
  const navigate = useNavigate()
  const { pathname } = useLocation()
  return (
    <Stack spacing={2} sx={{ p: 3, flex: 1, justifyContent: 'center', textAlign: 'center' }}>
      <Typography>{LOI_CHAO}</Typography>
      {daDangNhap ? (
        <Typography color="text.secondary">Trợ lý AI dành cho tài khoản bệnh nhân.</Typography>
      ) : (
        <Button
          variant="contained"
          onClick={() => {
            onDong()
            navigate(`/dang-nhap?quay-lai=${encodeURIComponent(pathname)}`)
          }}
        >
          Đăng nhập để trò chuyện
        </Button>
      )}
    </Stack>
  )
}

function HoiChoHoSo({ onDong }: { onDong: () => void }) {
  const [ds, setDs] = useState<HoSo[] | null>(null)
  const [chon, setChon] = useState<number | null | undefined>()
  const [loi, setLoi] = useState('')
  const [lanTai, setLanTai] = useState(0)
  useEffect(() => {
    let huy = false
    nguoiDungApi.hoSo().then((hoSo) => {
      if (huy) return
      const id = docHoSoDangChon()
      setChon(hoSo.find(h => h.id === id)?.id ?? hoSo[0]?.id ?? null)
      setDs(hoSo)
    })
      .catch((e) => { if (!huy) setLoi(layThongBaoLoi(e)) })
    return () => { huy = true }
  }, [lanTai])
  if (loi) return <Alert severity="error" action={<Button onClick={() => { setLoi(''); setLanTai(n => n + 1) }}>Thử lại</Button>}>{loi}</Alert>
  if (!ds) return <Typography role="status" sx={{ p: 2 }}>Đang tải hồ sơ…</Typography>

  const hoSoId = chon === undefined ? ds[0]?.id ?? null : chon
  return <>
    <Box sx={{ px: 2, py: 1.5, borderBottom: 1, borderColor: 'divider' }}>
      {ds.length ? <TextField select fullWidth size="small" label="Hỏi cho hồ sơ" value={hoSoId ?? ''}
        slotProps={{ select: { displayEmpty: true }, inputLabel: { shrink: true } }}
        onChange={e => {
          const id = e.target.value === '' ? null : Number(e.target.value)
          setChon(id)
          nhoHoSoDangChon(id)
        }}>
        {ds.map(h => <MenuItem key={h.id} value={h.id}>{h.hoTen} · #{h.id}</MenuItem>)}
        <MenuItem value="">Hội thoại chung của tài khoản</MenuItem>
      </TextField> : <Typography variant="body2">Bạn đang hỏi chung. Hãy tạo hồ sơ bệnh nhân để tra thông tin khám.</Typography>}
    </Box>
    <HoiThoai key={hoSoId ?? 'chung'} hoSo={ds.find(h => h.id === hoSoId)} onDong={onDong} />
  </>
}

function HoiThoai({ onDong, hoSo }: { onDong: () => void; hoSo?: HoSo }) {
  const hoSoId = hoSo?.id ?? null
  const { enqueueSnackbar } = useSnackbar()
  const [hoiThoaiId, setHoiThoaiId] = useState<number | null>(null)
  const [hoSoPhien, setHoSoPhien] = useState<number | null>(null)
  const [dong, setDong] = useState<DongChat[]>([])
  const [nhap, setNhap] = useState('')
  const [dangCho, setDangCho] = useState(false)
  const [loiMo, setLoiMo] = useState('')
  const [chatTuDo, setChatTuDo] = useState<boolean | null>(null)
  const [loiCheDo, setLoiCheDo] = useState(false)
  useEffect(() => {
    let huy = false
    const capNhat = () => {
      void troLyAiApi.chatTuDo().then(bat => {
        if (!huy) { setChatTuDo(bat); setLoiCheDo(false) }
      }).catch(() => { if (!huy) setLoiCheDo(true) })
    }
    capNhat()
    window.addEventListener('focus', capNhat)
    const id = window.setInterval(capNhat, 30_000)
    return () => { huy = true; window.removeEventListener('focus', capNhat); clearInterval(id) }
  }, [])
  const cuon = useRef<HTMLDivElement>(null)
  const theoTinMoi = useRef(true)
  const soTam = useRef(0)

  const mo = useCallback(() => {
    return troLyAiApi
      .mo(hoSoId)
      .then((h) => {
        if (hoSoId !== null && h.hoSoId !== hoSoId) throw new Error('Hội thoại chưa khớp với hồ sơ đã chọn.')
        setLoiMo('')
        setHoiThoaiId(h.id)
        setHoSoPhien(h.hoSoId)
        setDong(h.tinNhan.map((t) => ({ khoa: `t${t.id}`, laTroLy: t.laTroLy, noiDung: t.noiDung, the: t.the })))
      })
      .catch((e) => setLoiMo(layThongBaoLoi(e)))
  }, [hoSoId])

  useEffect(() => {
    void mo()
  }, [mo])

  useEffect(() => {
    const el = cuon.current
    if (el && theoTinMoi.current) el.scrollTop = el.scrollHeight
  }, [dong, dangCho])

  const gui = async (cauSan?: string, goiY?: GoiYChat) => {
    const noiDung = (cauSan ?? nhap).trim()
    if (!noiDung || dangCho || hoiThoaiId === null || (!goiY && !chatTuDo)) return
    theoTinMoi.current = true
    soTam.current += 1
    const tam: DongChat = { khoa: `tam-${soTam.current}`, laTroLy: false, noiDung }
    setDong((d) => [...d, tam])
    if (cauSan === undefined) setNhap('')
    setDangCho(true)
    try {
      const kq = goiY ? await troLyAiApi.gui(hoiThoaiId, noiDung, hoSoId, goiY) : await troLyAiApi.gui(hoiThoaiId, noiDung, hoSoId)
      setDong((d) => [
        ...d.filter((x) => x !== tam),
        { khoa: `t${kq.cauHoi.id}`, laTroLy: false, noiDung: kq.cauHoi.noiDung },
        { khoa: `t${kq.traLoi.id}`, laTroLy: true, noiDung: kq.traLoi.noiDung, the: kq.traLoi.the, capCuu: kq.capCuu },
      ])
    } catch (e) {
      if (isAxiosError(e) && e.response?.data?.title === 'CHAT_TU_DO_TAM_NGUNG') setChatTuDo(false)
      setDong((d) => d.filter((x) => x !== tam))
      if (cauSan === undefined) setNhap(noiDung)
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    } finally {
      setDangCho(false)
    }
  }

  /** Thẻ CHON_HO_SO: lưu hồ sơ vào phiên rồi hỏi lại câu của bệnh nhân ngay trước thẻ đó. */
  const chonHoSo = async (viTri: number, hoSoId: number) => {
    if (hoiThoaiId === null || dangCho) return
    try {
      await troLyAiApi.chonHoSo(hoiThoaiId, hoSoId)
      setHoSoPhien(hoSoId)
      const cauTruoc = dong.slice(0, viTri).reverse().find((x) => !x.laTroLy)
      if (cauTruoc) await gui(cauTruoc.noiDung, TAC_VU.find(t => t.cau === cauTruoc.noiDung)?.ma)
    } catch (e) {
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    }
  }

  const moMoi = async () => {
    if (hoiThoaiId === null || dangCho) return
    setDangCho(true)
    try {
      await troLyAiApi.dong(hoiThoaiId)
      setHoiThoaiId(null)
      setHoSoPhien(null)
      setDong([])
      setNhap('')
      await mo()
    } catch (e) {
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    } finally {
      setDangCho(false)
    }
  }

  return (
    <>
      <Box ref={cuon} onScroll={e => {
        const el = e.currentTarget
        theoTinMoi.current = el.scrollHeight - el.clientHeight - el.scrollTop <= 24
      }} sx={{ flex: 1, minHeight: 0, overflowY: 'auto', overscrollBehaviorY: 'contain', p: 2, bgcolor: MAU.nen }} aria-live="polite">
        <Stack spacing={1.25}>
          {loiMo && <Alert severity="error" action={<Button color="inherit" onClick={() => { setLoiMo(''); void mo() }}>Thử lại</Button>}>{loiMo}</Alert>}
          {!dong.length && (
            <Stack spacing={1.25} sx={{ py: 1 }}>
              <Typography variant="h6" component="h2">Bạn cần hỗ trợ gì hôm nay?</Typography>
              <Typography variant="body2" color="text.secondary">{LOI_CHAO}</Typography>
            </Stack>
          )}
          {dong.map((d, viTri) => (
            <Box key={d.khoa}>
              <BongChat laTroLy={d.laTroLy} noiDung={d.noiDung} />
              {d.capCuu && (
                <Alert
                  severity="error"
                  sx={{ mt: 1 }}
                  action={
                    <Button color="inherit" size="small" startIcon={<CallRoundedIcon />} href="tel:115">
                      Gọi 115
                    </Button>
                  }
                >
                  Tình huống khẩn cấp
                </Alert>
              )}
              {d.the?.map((t, i) => t.loai === 'CHON_KHOA_LICH' ? (
                <Stack key={i} direction="row" useFlexGap sx={{ flexWrap: 'wrap', gap: 0.75, mt: 1 }}>
                  {t.duLieu.tenKhoa.map((ten) => <Button key={ten} size="small" variant="outlined"
                    disabled={dangCho || hoiThoaiId === null} onClick={() => void gui(`Khoa ${ten} còn lịch khám không?`, 'LICH_THEO_KHOA')}>{ten}</Button>)}
                </Stack>
              ) : <TheTroLy key={i} the={t} onDong={onDong} hoSoPhien={hoSoPhien} hoSoDat={hoSo} onChonHoSo={(id) => void chonHoSo(viTri, id)} />)}
            </Box>
          ))}
          {dangCho && (
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', color: 'text.secondary' }}>
              <CircularProgress size={16} />
              <Typography variant="body2">Trợ lý đang soạn câu trả lời…</Typography>
            </Stack>
          )}
        </Stack>
      </Box>
      {chatTuDo === false && <Alert severity="warning" sx={{ py: 0 }}>
        <strong>Trợ lý ảo tạm thời ngưng phục vụ</strong><br />
        Trợ lý chỉ trả lời các nút gợi ý bên dưới. Bạn vẫn có thể đặt lịch trực tiếp qua <Link to="/tim-bac-si" onClick={onDong}>danh sách bác sĩ</Link>.
      </Alert>}
      {loiCheDo && chatTuDo === null && <Alert severity="info">Chưa tải được trạng thái chat tự do. Bạn vẫn có thể dùng các nút gợi ý.</Alert>}
      <Stack role="group" aria-label="Gợi ý của trợ lý" direction="row" useFlexGap
        sx={{ flexWrap: 'wrap', gap: 0.75, px: 1.5, py: 1, borderTop: 1, borderColor: 'divider', maxHeight: '23dvh', overflowY: 'auto', flexShrink: 0 }}>
        {TAC_VU.map(({ ma, cau }) => <Button key={ma} size="small" variant="outlined"
          disabled={hoiThoaiId === null || dangCho} onClick={() => void gui(cau, ma)}
          sx={{ borderRadius: 5, textTransform: 'none' }}>{cau}</Button>)}
      </Stack>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-end', p: 1.5, borderTop: 1, borderColor: 'divider' }}>
        <Tooltip title="Cuộc trò chuyện mới">
          <span>
            <IconButton onClick={moMoi} disabled={dangCho || hoiThoaiId === null} aria-label="Cuộc trò chuyện mới">
              <RestartAltRoundedIcon />
            </IconButton>
          </span>
        </Tooltip>
        <TextField
          fullWidth
          multiline
          maxRows={4}
          size="small"
          disabled={!chatTuDo}
          placeholder={chatTuDo === false ? 'Chọn một gợi ý bên trên' : 'Mô tả triệu chứng, hỏi lịch khám, đơn thuốc…'}
          value={nhap}
          onChange={(e) => setNhap(e.target.value.slice(0, 1000))}
          onKeyDown={(e) => {
            if (e.key === 'Enter' && !e.shiftKey) {
              e.preventDefault()
              void gui()
            }
          }}
          slotProps={{ htmlInput: { 'aria-label': 'Nội dung tin nhắn' } }}
        />
        <IconButton color="primary" onClick={() => void gui()} disabled={!chatTuDo || dangCho || hoiThoaiId === null || !nhap.trim()} aria-label="Gửi">
          <SendRoundedIcon />
        </IconButton>
      </Stack>
      <Typography variant="caption" color="text.secondary" sx={{ px: 2, pb: 1, textAlign: 'center' }}>
        Trợ lý không chẩn đoán, không kê thuốc, không đổi chỉ định của bác sĩ. Khẩn cấp hãy gọi 115.
      </Typography>
    </>
  )
}

function BongChat({ laTroLy, noiDung }: { laTroLy: boolean; noiDung: string }) {
  return (
    <Box
      sx={{
        alignSelf: laTroLy ? 'flex-start' : 'flex-end',
        ml: laTroLy ? 0 : 'auto',
        maxWidth: '85%',
        width: 'fit-content',
        px: 1.5,
        py: 1,
        borderRadius: 2,
        whiteSpace: 'pre-wrap',
        wordBreak: 'break-word',
        bgcolor: laTroLy ? '#fff' : MAU.chinh,
        color: laTroLy ? MAU.chu : '#fff',
        boxShadow: laTroLy ? 1 : 0,
        animation: hoatCanh('hienLen', CHUYEN_DONG.vua),
      }}
    >
      <Typography variant="body2">{noiDung}</Typography>
    </Box>
  )
}
