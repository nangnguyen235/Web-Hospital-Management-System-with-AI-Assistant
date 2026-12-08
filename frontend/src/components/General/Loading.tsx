import Box from '@mui/material/Box'
import CircularProgress from '@mui/material/CircularProgress'
import { hoatCanh } from '../../theme'

/** Vòng chờ hiện sau 200 ms — tải nhanh thì không nháy vòng quay. */
export default function Loading({ chieuCao = 240 }: { chieuCao?: number }) {
  return (
    <Box sx={{ minHeight: chieuCao, display: 'grid', placeItems: 'center', animation: hoatCanh('hienRa', 300, 200) }} role="status" aria-label="Đang tải">
      <CircularProgress />
    </Box>
  )
}
