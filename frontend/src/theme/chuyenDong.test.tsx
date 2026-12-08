import Box from '@mui/material/Box'
import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import HienDan from '../components/General/HienDan'
import SoDem from '../components/General/SoDem'
import { coChuyenDong, hoatCanh, theme } from './index'

const matchMediaGoc = window.matchMedia
afterEach(() => {
  window.matchMedia = matchMediaGoc
})

const giaMatchMedia = (giamChuyenDong: boolean) =>
  vi.fn().mockImplementation((q: string) => ({ matches: giamChuyenDong && q.includes('reduce'), media: q })) as unknown as typeof window.matchMedia

describe('chuyển động (frontend.md mục 4)', () => {
  it('hoatCanh chèn @keyframes vào trang khi dùng trong sx', () => {
    render(
      <ThemeProvider theme={theme}>
        <Box data-testid="hop" sx={{ animation: hoatCanh('hienLen') }} />
      </ThemeProvider>,
    )
    const css = Array.from(document.querySelectorAll('style')).map((s) => s.textContent).join('\n')
    expect(css).toMatch(/@keyframes [\w-]+\{from\{opacity:0;/)
    expect(screen.getByTestId('hop')).toBeInTheDocument()
  })

  it('tôn trọng "giảm chuyển động" của hệ điều hành', () => {
    window.matchMedia = giaMatchMedia(true)
    expect(coChuyenDong()).toBe(false)
    window.matchMedia = giaMatchMedia(false)
    expect(coChuyenDong()).toBe(true)
  })

  it('giảm chuyển động: số liệu và nội dung hiện ngay, không ẩn', () => {
    window.matchMedia = giaMatchMedia(true)
    render(
      <HienDan>
        <span>
          <SoDem giaTri={1250} />
        </span>
      </HienDan>,
    )
    expect(screen.getByText('1.250')).toBeVisible()
  })
})
