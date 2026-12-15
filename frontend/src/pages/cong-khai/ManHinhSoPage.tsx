import FullscreenRoundedIcon from '@mui/icons-material/FullscreenRounded'
import Box from '@mui/material/Box'
import IconButton from '@mui/material/IconButton'
import Typography from '@mui/material/Typography'
import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { BRAND } from '../../config/brand'
import { layThongBaoLoi } from '../../services/api'
import { lichKhamApi } from '../../services/lichKham'
import { hoSoBenhAnApi, type SoPhongXetNghiem } from '../../services/hoSoBenhAn'
import { MAU } from '../../theme'
import { CHU_KY_CAP_NHAT_MS, dinhDangSo } from './manHinhSo'

type BangSo = Pick<SoPhongXetNghiem, 'tenPhong' | 'soDangGoi' | 'cacSoTiepTheo'> & { tenKhoa?: string }

export default function ManHinhSoPage() {
  const { lichKhamId = '', phongId } = useParams()
  const [duLieu, setDuLieu] = useState<BangSo | null>(null)
  const [loi, setLoi] = useState<string | null>(null)

  useEffect(() => {
    let huy = false
    let timer: number
    const tai = async () => {
      try {
        const d = phongId ? await hoSoBenhAnApi.soPhong(Number(phongId)) : await lichKhamApi.soDangGoi(lichKhamId)
        if (huy) return
        setDuLieu(d)
        setLoi(null)
      } catch (e) {
        if (huy) return
        setDuLieu(null)
        setLoi(layThongBaoLoi(e))
      }
      timer = window.setTimeout(tai, CHU_KY_CAP_NHAT_MS)
    }
    tai()
    return () => {
      huy = true
      window.clearTimeout(timer)
    }
  }, [lichKhamId, phongId])

  const toanManHinh = () => {
    document.documentElement.requestFullscreen?.().catch(() => undefined)
  }

  const cacSo = duLieu?.cacSoTiepTheo ?? []
  return (
    <Box sx={{ height: '100vh', display: 'grid', gridTemplateRows: '1fr auto', bgcolor: MAU.nen, color: MAU.chu, position: 'relative' }}>
      <IconButton onClick={toanManHinh} sx={{ position: 'absolute', top: 8, right: 8, opacity: 0.4 }} aria-label="Toàn màn hình">
        <FullscreenRoundedIcon />
      </IconButton>
      <Box sx={{ display: 'grid', gridTemplateColumns: { md: '3fr 2fr' }, alignItems: 'center', gap: 3, px: '6vw', py: 4 }}>
        <Box sx={{ textAlign: 'center' }} aria-live="polite">
          <Typography sx={{ fontSize: 'clamp(24px, 4vw, 60px)', fontWeight: 700 }}>Đang gọi</Typography>
          <Typography sx={{ fontSize: 'clamp(108px, min(19vw, 30vh), 300px)', fontWeight: 800, lineHeight: 1.12, color: MAU.chinh }}>
            {duLieu?.soDangGoi ? dinhDangSo(duLieu.soDangGoi) : '--'}
          </Typography>
          <Typography variant="h5">{duLieu?.soDangGoi ? 'Mời vào phòng' : 'Vui lòng chờ'}</Typography>
        </Box>
        <Box sx={{ bgcolor: 'white', p: 3, borderRadius: 4, boxShadow: 2 }}>
          <Typography variant="h5" sx={{ fontWeight: 700 }}>Các số tiếp theo</Typography>
          {duLieu && !cacSo.length && <Typography sx={{ mt: 2 }}>Chưa có số chờ tiếp theo</Typography>}
          {cacSo.map((n, i) => (
            <Box key={n} sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', borderTop: '1px solid #dfe9ee', mt: 1 }}>
              <Typography sx={{ fontSize: 'clamp(28px, 5vh, 58px)', fontWeight: 700 }} color={MAU.chinh}>{dinhDangSo(n)}</Typography>
              <Typography variant="h6">{i === 0 ? 'Chuẩn bị' : 'Chờ gọi'}</Typography>
            </Box>
          ))}
        </Box>
      </Box>
      <Box sx={{ textAlign: 'center', py: 2 }}>
        <Typography sx={{ fontSize: { xs: 24, md: 32 }, fontWeight: 700, color: MAU.xanhSang, textTransform: 'uppercase' }}>
          {BRAND.tenDayDu}
        </Typography>
        {loi ? (
          <Typography sx={{ fontSize: { xs: 22, md: 34 }, color: 'error.main' }}>{loi}</Typography>
        ) : (
          <>
            <Typography sx={{ fontSize: { xs: 24, md: 40 }, fontWeight: 500 }}>{duLieu?.tenKhoa}</Typography>
            <Typography sx={{ fontSize: { xs: 24, md: 40 }, fontWeight: 500 }}>{duLieu && (/^phòng/i.test(duLieu.tenPhong) ? duLieu.tenPhong : `${phongId ? 'Phòng xét nghiệm' : 'Phòng khám'} ${duLieu.tenPhong}`)}</Typography>
          </>
        )}
      </Box>
    </Box>
  )
}
