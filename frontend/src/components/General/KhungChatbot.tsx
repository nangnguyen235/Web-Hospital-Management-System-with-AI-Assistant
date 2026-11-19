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
import { useSnackbar } from 'notistack'
import { useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { layThongBaoLoi } from '../../services/api'
import { troLyAiApi, type GoiYKhoa } from '../../services/troLyAi'
import { CHUYEN_DONG, GRADIENT, hoatCanh, MAU } from '../../theme'

interface DongChat {
  khoa: string
  laTroLy: boolean
  noiDung: string
  goiY?: GoiYKhoa | null
  capCuu?: boolean
}

const LOI_CHAO =
  'Xin chào! Mình là Trợ lý AI của TheHos. Bạn hãy mô tả triệu chứng để mình gợi ý chuyên khoa, hoặc hỏi cách đặt khám, thanh toán, xem kết quả nhé.'

/** Nội dung khung chat AI 1 (FR-BN-17): bệnh nhân chat → câu trả lời + khoa gợi ý (BR-23). Chỉ vai trò BENH_NHAN. */
export default function KhungChatbot({ onDong }: { onDong: () => void }) {
  const { thongTin } = useAuth()
  const laBenhNhan = thongTin?.vaiTro === 'BENH_NHAN'
  return (
    <Stack sx={{ height: '100%' }}>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', px: 2, py: 1.5, color: '#fff', background: GRADIENT.dangNhap }}>
        <Avatar sx={{ bgcolor: 'rgba(255,255,255,0.2)', width: 36, height: 36 }}>
          <SmartToyRoundedIcon fontSize="small" />
        </Avatar>
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography sx={{ fontWeight: 700, lineHeight: 1.2 }}>Trợ lý AI TheHos</Typography>
          <Typography variant="caption" sx={{ opacity: 0.9 }}>
            Gợi ý chuyên khoa · không thay thế bác sĩ
          </Typography>
        </Box>
        <IconButton onClick={onDong} aria-label="Đóng trợ lý" sx={{ color: '#fff' }}>
          <CloseRoundedIcon />
        </IconButton>
      </Stack>
      {laBenhNhan ? <HoiThoai onDong={onDong} /> : <MoiDangNhap daDangNhap={!!thongTin} onDong={onDong} />}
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

function HoiThoai({ onDong }: { onDong: () => void }) {
  const { enqueueSnackbar } = useSnackbar()
  const navigate = useNavigate()
  const [hoiThoaiId, setHoiThoaiId] = useState<number | null>(null)
  const [dong, setDong] = useState<DongChat[]>([])
  const [nhap, setNhap] = useState('')
  const [dangCho, setDangCho] = useState(false)
  const cuon = useRef<HTMLDivElement>(null)

  const mo = () =>
    troLyAiApi
      .mo()
      .then((h) => {
        setHoiThoaiId(h.id)
        setDong(h.tinNhan.map((t) => ({ khoa: `t${t.id}`, laTroLy: t.laTroLy, noiDung: t.noiDung })))
      })
      .catch((e) => enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' }))

  useEffect(() => {
    void mo()
    // chỉ mở một lần khi hiện khung chat
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    const el = cuon.current
    if (el) el.scrollTop = el.scrollHeight
  }, [dong, dangCho])

  const gui = async () => {
    const noiDung = nhap.trim()
    if (!noiDung || dangCho || hoiThoaiId === null) return
    const tam: DongChat = { khoa: `tam-${Date.now()}`, laTroLy: false, noiDung }
    setDong((d) => [...d, tam])
    setNhap('')
    setDangCho(true)
    try {
      const kq = await troLyAiApi.gui(hoiThoaiId, noiDung)
      setDong((d) => [
        ...d.filter((x) => x !== tam),
        { khoa: `t${kq.cauHoi.id}`, laTroLy: false, noiDung: kq.cauHoi.noiDung },
        { khoa: `t${kq.traLoi.id}`, laTroLy: true, noiDung: kq.traLoi.noiDung, goiY: kq.goiY, capCuu: kq.capCuu },
      ])
    } catch (e) {
      setDong((d) => d.filter((x) => x !== tam))
      setNhap(noiDung)
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    } finally {
      setDangCho(false)
    }
  }

  const moMoi = async () => {
    if (hoiThoaiId === null || dangCho) return
    try {
      await troLyAiApi.dong(hoiThoaiId)
      await mo()
    } catch (e) {
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    }
  }

  return (
    <>
      <Box ref={cuon} sx={{ flex: 1, overflowY: 'auto', p: 2, bgcolor: MAU.nen }} aria-live="polite">
        <Stack spacing={1.25}>
          <BongChat laTroLy noiDung={LOI_CHAO} />
          {dong.map((d) => (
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
              {d.goiY && (
                <Button
                  size="small"
                  variant="outlined"
                  sx={{ mt: 1, bgcolor: '#fff' }}
                  onClick={() => {
                    onDong()
                    navigate(`/tim-bac-si?khoaId=${d.goiY!.khoaId}`)
                  }}
                >
                  Xem bác sĩ khoa {d.goiY.tenKhoa}
                </Button>
              )}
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
          placeholder="Mô tả triệu chứng hoặc đặt câu hỏi…"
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
        <IconButton color="primary" onClick={() => void gui()} disabled={dangCho || !nhap.trim()} aria-label="Gửi">
          <SendRoundedIcon />
        </IconButton>
      </Stack>
      <Typography variant="caption" color="text.secondary" sx={{ px: 2, pb: 1, textAlign: 'center' }}>
        Trợ lý không chẩn đoán, không kê thuốc. Khẩn cấp hãy gọi 115.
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
