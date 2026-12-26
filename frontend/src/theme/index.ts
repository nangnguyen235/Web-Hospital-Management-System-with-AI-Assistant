import { alpha, createTheme, keyframes, type Shadows } from '@mui/material/styles'

export const MAU = {
  chinh: '#00776F',
  xanhDam: '#103B48',
  xanh: '#086377',
  xanhSang: '#007989',
  xanhNhat: '#7CDECE',
  xanhRatNhat: '#D0F1EC',
  chu: '#103442',
  nen: '#F6FAFA',
  nenDatKham: '#ECF6F5',
  xoa: '#C63D45',
} as const

export const GRADIENT = {
  nut: 'linear-gradient(45deg, #00776F 30%, #006B71 90%)',
  dangNhap: 'linear-gradient(90deg, #027C70 0%, #00696C 100%)',
  hero: 'linear-gradient(120deg, #103B48 0%, #00776F 100%)',
  dauThe: 'linear-gradient(90deg, #096D78 0%, #00776F 100%)',
  sidebarAdmin: 'linear-gradient(180deg, #103F4D 0%, #092836 100%)',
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
const bong = (y: number, mo: number, a: number) => `0 ${y}px ${mo}px rgba(15, 71, 74, ${a})`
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
    error: { main: MAU.xoa },
    divider: '#D9E7E6',
    background: { default: MAU.nen },
    text: { primary: MAU.chu, secondary: '#48636C' },
  },
  typography: {
    fontFamily: '"Be Vietnam Pro", Arial, sans-serif',
    button: { fontWeight: 600, textTransform: 'none' },
    h4: { fontWeight: 700, letterSpacing: '-0.035em' },
    h5: { fontWeight: 700, letterSpacing: '-0.025em' },
    body1: { lineHeight: 1.6 },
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
          borderRadius: 12, minHeight: 44,
          '&.Mui-disabled': { backgroundImage: 'none' },
          transition: chuyen('background-color', 'box-shadow', 'border-color', 'color', 'transform'),
          '&:active': { transform: 'scale(0.98)' },
        },
        contained: {
          boxShadow: BONG[2],
          [KHI_HOVER]: { '&:hover': { boxShadow: BONG[4], transform: 'translateY(-1px)' } },
        },
      },
    },
    MuiTab: { styleOverrides: { root: { textTransform: 'none', fontWeight: 600 } } },
    MuiTabs: { styleOverrides: { indicator: { height: 3, borderRadius: 3 } } },
    MuiIconButton: {
      styleOverrides: { root: { transition: chuyen('background-color', 'color', 'transform'), '&:active': { transform: 'scale(0.92)' } } },
    },
    MuiPaper: {
      styleOverrides: {
        root: { transition: chuyen('box-shadow', 'border-color', 'transform') },
        rounded: { borderRadius: 16 },
      },
    },
    MuiCard: { styleOverrides: { root: { borderRadius: 18 } } },
    MuiListItemButton: {
      styleOverrides: { root: { transition: chuyen('background-color', 'color', 'padding-left') } },
    },
    MuiTableRow: { styleOverrides: { root: { transition: `background-color ${CHUYEN_DONG.nhanh}ms ${CHUYEN_DONG.ra}` } } },
    MuiTableCell: { styleOverrides: { head: { fontWeight: 600, color: MAU.chu, backgroundColor: alpha(MAU.xanhRatNhat, 0.35) } } },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          borderRadius: 12,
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
