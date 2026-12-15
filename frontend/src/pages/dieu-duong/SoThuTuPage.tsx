import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import MenuItem from '@mui/material/MenuItem'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useSnackbar } from 'notistack'
import { useEffect, useState } from 'react'
import ChonPhong from '../../components/General/ChonPhong'
import PageHeader from '../../components/General/PageHeader'
import { useLichHomNayCuaPhong } from '../../hooks/useLichHomNayCuaPhong'
import { layThongBaoLoi } from '../../services/api'
import { lichKhamApi, TEN_BUOI, type SoDangGoi } from '../../services/lichKham'
import { GRADIENT } from '../../theme'

/** FR-DD-07, BR-15: "Gọi tiếp" từng số của lịch phòng hôm nay; thông báo đến lượt gửi qua sự kiện LuotKhamDaGoi. */
export default function SoThuTuPage() {
  const { enqueueSnackbar } = useSnackbar()
  const { phong, chonPhong, lich, lichId, setLichId } = useLichHomNayCuaPhong()
  const [so, setSo] = useState<SoDangGoi | null>(null)
  const [dangGoi, setDangGoi] = useState(false)

  useEffect(() => {
    if (lichId === '' || dangGoi) return
    let huy = false
    const tai = () => lichKhamApi.soDangGoi(lichId).then(d => !huy && setSo(d)).catch(() => !huy && setSo(null))
    tai()
    const timer = window.setInterval(tai, 5000)
    return () => { huy = true; window.clearInterval(timer) }
  }, [lichId, dangGoi])

  const goiTiep = async () => {
    if (lichId === '' || dangGoi) return
    setDangGoi(true)
    setSo(null)
    try {
      await lichKhamApi.goiTiep(lichId)
    } catch (e) {
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    } finally {
      setDangGoi(false)
    }
  }

  return (
    <>
      <PageHeader tieuDe="Số thứ tự" />
      <Paper elevation={2} sx={{ p: 2.5, mb: 3 }}>
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
          <ChonPhong
            loai="PHONG_KHAM"
            onChon={(p) => {
              chonPhong(p)
              setSo(null)
            }}
          />
          <TextField select label="Lịch khám hôm nay" value={lichId} onChange={(e) => {
              setLichId(Number(e.target.value))
              setSo(null)
            }} sx={{ minWidth: 300 }} disabled={lich.length === 0}
            helperText={phong && lich.length === 0 ? 'Phòng không có lịch khám hôm nay' : ' '}>
            {lich.map((l) => (
              <MenuItem key={l.id} value={l.id}>
                Buổi {TEN_BUOI[l.buoi].toLowerCase()} · {l.tenBacSi} · {l.soDaDat} lượt
              </MenuItem>
            ))}
          </TextField>
        </Stack>
      </Paper>
      {so && (
        <Paper elevation={2} sx={{ p: 4, textAlign: 'center' }}>
          <Typography variant="h6">Số đang gọi</Typography>
          <Typography sx={{ fontSize: 96, fontWeight: 700, color: 'primary.main', lineHeight: 1.2 }}>
            {so.soDangGoi > 0 ? so.soDangGoi : '--'}
          </Typography>
          <Typography color="text.secondary" sx={{ mb: 3 }}>
            Tiếp theo: {so.cacSoTiepTheo?.join(', ') || 'chưa có số chờ'}
          </Typography>
          <Box sx={{ display: 'flex', gap: 2, justifyContent: 'center' }}>
            <Button size="large" variant="contained" disabled={dangGoi || !so.cacSoTiepTheo?.length} onClick={goiTiep} sx={{ background: GRADIENT.nut, fontWeight: 700, px: 6 }}>
              Gọi số tiếp theo
            </Button>
            <Button size="large" variant="outlined" href={`/man-hinh-so/${so.lichKhamId}`} target="_blank">
              Mở màn hình số
            </Button>
          </Box>
        </Paper>
      )}
    </>
  )
}
