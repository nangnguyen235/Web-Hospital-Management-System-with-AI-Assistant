import { alpha, createTheme, keyframes, type Shadows } from '@mui/material/styles'

/** Bảng màu theo cách trình bày của web TheDuck (frontend.md mục 4). */
export const MAU = {
  chinh: '#003a91',
  xanhDam: '#17496c',
  xanh: '#0b5394',
  xanhSang: '#00a9dd',
  xanhNhat: '#6fccea',
  xanhRatNhat: '#cfe2f3',
  chu: '#003553',
  nen: '#F5F7FB',
  nenDatKham: '#E8F2F7',
  xoa: '#f0857f',
} as const

export const GRADIENT = {
  nut: 'linear-gradient(45deg, #42a5f5 30%, #6fccea 90%)',
  dangNhap: 'linear-gradient(90deg, #4dc9e6 0%, #0974f1 100%)',
  hero: 'linear-gradient(120deg, #167ce9 0%, #79efb4 100%)',
  dauThe: 'linear-gradient(90deg, #5ab2f7 0%, #12cff3 100%)',
  sidebarAdmin: 'linear-gradient(180deg, #000428 0%, #043765 100%)',
} as const

/**
 * Token chuyển động (frontend.md mục 4): phản hồi nhanh 150 ms, đổi trạng thái 250 ms, xuất hiện 400–500 ms;
 * vào màn dùng ease-out (giảm tốc khi tới nơi). Máy bật "giảm chuyển động" thì CssBaseline tắt hết.
 */
export const CHUYEN_DONG = {
  nhanh: 150,
  vua: 250,
  cham: 450,
  ra: 'cubic-bezier(0.2, 0, 0, 1)',
} as const

export const HIEU_UNG = {
  hienLen: keyframes`from { opacity: 0; transform: translateY(14px); } to { opacity: 1; transform: none; }`,
  hienRa: keyframes`from { opacity: 0; } to { opacity: 1; }`,
  phongTo: keyframes`from { opacity: 0; transform: scale(0.6); } to { opacity: 1; transform: none; }`,
  truotPhai: keyframes`from { opacity: 0; transform: translateX(-24px); } to { opacity: 1; transform: none; }`,
}

/** Chuỗi `animation` dùng chung: hiệu ứng + thời lượng + độ trễ (ms). Emotion tự chèn @keyframes khi gặp tên. */
export const hoatCanh = (hieuUng: keyof typeof HIEU_UNG, ms: number = CHUYEN_DONG.cham, tre = 0) =>
  `${HIEU_UNG[hieuUng].toString()} ${ms}ms ${CHUYEN_DONG.ra} ${tre}ms both`

/** Có nên chạy chuyển động do JS điều khiển không (đếm số, hiện khi cuộn). jsdom/SSR không có matchMedia → không. */
export function coChuyenDong(): boolean {
  return (
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    !window.matchMedia('(prefers-reduced-motion: reduce)').matches
  )
}

/** Hover chỉ áp dụng trên thiết bị có chuột (tránh "dính" hover trên màn hình cảm ứng). */
export const KHI_HOVER = '@media (hover: hover)'

// Bóng đổ mềm, ngả xanh navy thay cho bóng xám mặc định
const BONG_GOC = createTheme().shadows
const bong = (y: number, mo: number, a: number) => `0 ${y}px ${mo}px rgba(16, 42, 90, ${a})`
const BONG = [...BONG_GOC] as Shadows
BONG[1] = `${bong(1, 2, 0.06)}, ${bong(1, 3, 0.08)}`
BONG[2] = `${bong(2, 6, 0.07)}, ${bong(1, 2, 0.05)}`
BONG[3] = `${bong(4, 12, 0.08)}, ${bong(1, 3, 0.05)}`
BONG[4] = `${bong(8, 20, 0.1)}, ${bong(2, 4, 0.05)}`
BONG[6] = `${bong(12, 28, 0.12)}, ${bong(2, 6, 0.06)}`
BONG[8] = `${bong(16, 36, 0.14)}, ${bong(4, 8, 0.06)}`

const chuyen = (...thuocTinh: string[]) =>
  thuocTinh.map((t) => `${t} ${CHUYEN_DONG.vua}ms ${CHUYEN_DONG.ra}`).join(', ')

export const theme = createTheme({
  palette: {
    primary: { main: MAU.chinh },
    secondary: { main: MAU.xanhSang },
    error: { main: '#ff3d3d' },
    background: { default: MAU.nen },
    text: { primary: MAU.chu },
  },
  typography: {
    fontFamily: 'Roboto, "Helvetica Neue", Arial, sans-serif',
    button: { fontWeight: 600 },
  },
  shape: { borderRadius: 8 },
  shadows: BONG,
  components: {
    MuiCssBaseline: {
      styleOverrides: {
        html: { scrollBehavior: 'smooth' },
        '::selection': { background: MAU.xanhRatNhat },
        '@media (prefers-reduced-motion: reduce)': {
          html: { scrollBehavior: 'auto' },
          '*, *::before, *::after': {
            animationDuration: '0.01ms !important',
            animationIterationCount: '1 !important',
            transitionDuration: '0.01ms !important',
          },
        },
      },
    },
    MuiButtonBase: {
      styleOverrides: {
        // Vòng focus rõ ràng khi dùng bàn phím (không xóa focus ring)
        root: { '&.Mui-focusVisible': { outline: `3px solid ${alpha(MAU.xanhSang, 0.6)}`, outlineOffset: 2 } },
      },
    },
    MuiButton: {
      styleOverrides: {
        root: {
          borderRadius: 10,
          transition: chuyen('background-color', 'box-shadow', 'border-color', 'color', 'transform'),
          '&:active': { transform: 'scale(0.98)' },
        },
        contained: {
          boxShadow: BONG[2],
          [KHI_HOVER]: { '&:hover': { boxShadow: BONG[4], transform: 'translateY(-1px)' } },
        },
      },
    },
    MuiIconButton: {
      styleOverrides: { root: { transition: chuyen('background-color', 'color', 'transform'), '&:active': { transform: 'scale(0.92)' } } },
    },
    MuiPaper: {
      styleOverrides: {
        root: { transition: chuyen('box-shadow', 'border-color', 'transform') },
        rounded: { borderRadius: 12 },
      },
    },
    MuiCard: { styleOverrides: { root: { borderRadius: 14 } } },
    MuiListItemButton: {
      styleOverrides: { root: { transition: chuyen('background-color', 'color', 'padding-left') } },
    },
    MuiTableRow: { styleOverrides: { root: { transition: `background-color ${CHUYEN_DONG.nhanh}ms ${CHUYEN_DONG.ra}` } } },
    MuiTableCell: { styleOverrides: { head: { fontWeight: 600, color: MAU.chu, backgroundColor: alpha(MAU.xanhRatNhat, 0.35) } } },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          transition: chuyen('box-shadow'),
          '&.Mui-focused': { boxShadow: `0 0 0 4px ${alpha(MAU.chinh, 0.1)}` },
        },
      },
    },
    MuiDialog: { styleOverrides: { paper: { borderRadius: 16 } } },
    MuiMenu: { styleOverrides: { paper: { borderRadius: 12, boxShadow: BONG[6] } } },
    MuiTooltip: { defaultProps: { arrow: true } },
    MuiChip: { styleOverrides: { root: { fontWeight: 500 } } },
    MuiAccordion: { styleOverrides: { root: { borderRadius: 12, transition: chuyen('box-shadow', 'border-color') } } },
  },
})
