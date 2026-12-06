import Box from '@mui/material/Box'
import Container from '@mui/material/Container'
import Typography from '@mui/material/Typography'
import { useNavigate, useSearchParams } from 'react-router-dom'
import DanhSachBacSi from '../../components/General/DanhSachBacSi'
import { MAU } from '../../theme'
import { ghiDon, type TiepTucDatKham } from '../benh-nhan/datKham'

/** FR-BN-07: tìm bác sĩ công khai; bấm Đặt khám thì vào luồng đặt khám với bác sĩ đã chọn. `?khoaId=` lọc sẵn khoa (chatbot). */
export default function TimBacSiPage() {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const khoaId = Number(params.get('khoaId')) || undefined
  return (
    <Box sx={{ bgcolor: MAU.nenDatKham, py: 5, minHeight: '70vh' }}>
      <Container maxWidth="lg">
        <Typography variant="h4" sx={{ fontWeight: 700, color: MAU.chinh, textAlign: 'center', mb: 4 }}>
          Tìm bác sĩ
        </Typography>
        <DanhSachBacSi
          key={khoaId ?? 'tat-ca'}
          khoaIdBanDau={khoaId}
          onChon={(b) => {
            ghiDon({ bacSi: b, kenhDat: 'WEB' })
            navigate('/dat-kham/chon-ho-so', { state: { daChonBacSi: true } satisfies TiepTucDatKham })
          }}
        />
      </Container>
    </Box>
  )
}
