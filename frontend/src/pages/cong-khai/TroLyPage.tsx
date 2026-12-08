import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import KhungChatbot from '../../components/General/KhungChatbot'

export default function TroLyPage() {
  return (
    <Container maxWidth="md" sx={{ py: { xs: 1, sm: 3 } }}>
      <Paper variant="outlined" sx={{ height: 'clamp(400px, 76dvh, 840px)', borderRadius: 3, overflow: 'hidden' }}>
        <KhungChatbot trangRieng onDong={() => {}} />
      </Paper>
    </Container>
  )
}
