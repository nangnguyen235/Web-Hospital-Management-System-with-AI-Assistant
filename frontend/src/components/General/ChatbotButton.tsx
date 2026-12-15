import CloseRoundedIcon from '@mui/icons-material/CloseRounded'
import SmartToyRoundedIcon from '@mui/icons-material/SmartToyRounded'
import Fab from '@mui/material/Fab'
import Paper from '@mui/material/Paper'
import Tooltip from '@mui/material/Tooltip'
import { useState } from 'react'
import { CHUYEN_DONG, GRADIENT, hoatCanh, KHI_HOVER } from '../../theme'
import KhungChatbot from './KhungChatbot'

/** Nút nổi mở chatbot AI 1 (FR-BN-17) — khung chat neo góc phải dưới, trên nút. */
export default function ChatbotButton() {
  const [mo, setMo] = useState(false)
  return (
    <>
      {mo && (
        <Paper
          role="dialog"
          aria-label="Trợ lý AI TheHos"
          elevation={8}
          sx={{
            position: 'fixed',
            right: { xs: 16, sm: 24 },
            bottom: 96,
            width: { xs: 'calc(100vw - 32px)', sm: 420 },
            height: { xs: 'calc(100dvh - 120px)', sm: 600 },
            maxHeight: 'calc(100dvh - 120px)',
            overflow: 'hidden',
            borderRadius: 4,
            zIndex: (t) => t.zIndex.modal,
            display: 'flex',
            flexDirection: 'column',
            transformOrigin: 'bottom right',
            animation: hoatCanh('phongTo', CHUYEN_DONG.vua),
          }}
        >
          <KhungChatbot onDong={() => setMo(false)} />
        </Paper>
      )}
      <Tooltip title={mo ? 'Đóng trợ lý' : 'Trợ lý AI tư vấn & đặt khám'}>
        <Fab
          onClick={() => setMo((m) => !m)}
          sx={{
            position: 'fixed',
            right: { xs: 4, sm: 18 },
            width: { xs: 44, sm: 56 }, height: { xs: 44, sm: 56 },
            bottom: 'max(20px, env(safe-area-inset-bottom))',
            boxShadow: '0 8px 24px #00686035', border: '3px solid white',
            color: '#fff',
            background: GRADIENT.dangNhap,
            animation: hoatCanh('phongTo', CHUYEN_DONG.cham, 600),
            transition: `transform ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}, box-shadow ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}`,
            [KHI_HOVER]: { '&:hover': { transform: 'scale(1.08)', boxShadow: 8 } },
          }}
          aria-label={mo ? 'Đóng trợ lý AI' : 'Mở trợ lý AI'}
        >
          {mo ? <CloseRoundedIcon /> : <SmartToyRoundedIcon />}
        </Fab>
      </Tooltip>
    </>
  )
}
