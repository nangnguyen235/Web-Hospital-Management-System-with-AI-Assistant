import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { useSnackbar } from 'notistack'
import { useState, type FormEvent, type ReactNode } from 'react'
import { layThongBaoLoi } from '../../services/api'
import { nguoiDungApi, type HoSo } from '../../services/nguoiDung'

interface Props {
  /** Nhận danh sách hồ sơ tìm được (trang tự hiện bằng `BangHoSo`). */
  onTimThay: (ds: HoSo[]) => void
  /** Nút thêm cuối hàng (vd "Hồ sơ mới" ở quầy). */
  nutPhu?: ReactNode
}

/** Form tra hồ sơ theo họ tên + CCCD của điều dưỡng (FR-DD-04, 06, 08), dùng chung cho tiếp nhận và quầy. */
export default function FormTraBenhNhan({ onTimThay, nutPhu }: Props) {
  const { enqueueSnackbar } = useSnackbar()
  const [ten, setTen] = useState('')
  const [cccd, setCccd] = useState('')

  const tra = async (e: FormEvent) => {
    e.preventDefault()
    if (!ten.trim() && !cccd.trim()) return
    try {
      onTimThay(await nguoiDungApi.traHoSo(ten.trim(), cccd.trim()))
    } catch (err) {
      enqueueSnackbar(layThongBaoLoi(err), { variant: 'error' })
    }
  }

  return (
    <Box component="form" onSubmit={tra}>
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ mb: 2 }}>
        <TextField fullWidth label="Họ tên" value={ten} onChange={(e) => setTen(e.target.value)} />
        <TextField fullWidth label="Số CCCD" value={cccd} onChange={(e) => setCccd(e.target.value)} />
        <Button type="submit" variant="outlined">
          Tìm
        </Button>
        {nutPhu}
      </Stack>
    </Box>
  )
}
