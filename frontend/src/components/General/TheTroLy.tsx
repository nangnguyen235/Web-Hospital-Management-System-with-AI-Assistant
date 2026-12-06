import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded'
import MenuBookRoundedIcon from '@mui/icons-material/MenuBookRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import LinearProgress from '@mui/material/LinearProgress'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useSnackbar } from 'notistack'
import { useEffect, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { ghiDon, docDon, type TiepTucDatKham } from '../../pages/benh-nhan/datKham'
import { layThongBaoLoi } from '../../services/api'
import { danhMucApi, type Khoa } from '../../services/danhMuc'
import { vienPhiApi, TEN_TRANG_THAI_GD } from '../../services/vienPhi'
import { hoSoBenhAnApi, type BenhAn } from '../../services/hoSoBenhAn'
import { lichKhamApi, MAU_TRANG_THAI_PHIEU, TEN_BUOI, TEN_TRANG_THAI_PHIEU } from '../../services/lichKham'
import { nguoiDungApi, type HoSo } from '../../services/nguoiDung'
import type { LichTrongThe, MucThongTin, TheTroLy as KieuThe } from '../../services/troLyAi'
import { dinhDangTien, hienNgay, ngayISO } from '../../utils/dinhDang'
import BangDonThuoc from './BangDonThuoc'
import Loading from './Loading'
import { nhoHoSoDangChon } from '../../utils/hoSoDangChon'

interface Props {
  the: KieuThe
  /** Đóng khung chat trước khi chuyển trang. */
  onDong: () => void
  /** Thẻ CHON_HO_SO: bệnh nhân chọn hồ sơ → khung chat lưu vào phiên rồi hỏi lại. */
  onChonHoSo: (hoSoId: number) => void
  /** Hồ sơ đang chọn trong phiên chat (null = chưa chọn) — "Đặt lịch này" đặt cho đúng hồ sơ này. */
  hoSoPhien?: number | null
  hoSoDat?: HoSo
}

/** Thẻ của trợ lý (BR-23): dựng từ kết quả công cụ; dữ liệu cá nhân lấy bằng API có sẵn với JWT của bệnh nhân. */
export default function TheTroLy({ the, onDong, onChonHoSo, hoSoPhien = null, hoSoDat }: Props) {
  const dat = useDatVoiBacSi(onDong, hoSoPhien, hoSoDat)
  switch (the.loai) {
    case 'DANH_MUC_KHOA':
      return <DanhMucKhoa onDong={onDong} />
    case 'LICH_KHAM':
      return <TheLich lich={the.duLieu.lich} dat={dat} />
    case 'THONG_TIN':
      return <TheThongTin muc={the.duLieu.muc} hoSoId={the.duLieu.hoSoId} onDong={onDong} />
    case 'THEO_DOI':
      return <TheTheoDoi d={the.duLieu} dat={dat} />
    case 'CHON_HO_SO':
      return <TheChonHoSo onChon={onChonHoSo} />
    case 'GOI_Y_KHOA':
      return (
        <DiToi onDong={onDong} url={`/tim-bac-si?khoaId=${the.duLieu.khoaId}`}>
          Xem bác sĩ khoa {the.duLieu.tenKhoa}
        </DiToi>
      )
    case 'NGUON':
      return (
        <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center', color: 'text.secondary', mt: 0.5 }}>
          <MenuBookRoundedIcon sx={{ fontSize: 14 }} />
          <Typography variant="caption">Nguồn: {the.duLieu.nguon.map((n) => n.tieuDe).join(' · ')}</Typography>
        </Stack>
      )
  }
}

function DanhMucKhoa({ onDong }: { onDong: () => void }) {
  const [ds, setDs] = useState<Khoa[] | null>(null)
  const [loi, setLoi] = useState('')
  useEffect(() => {
    let huy = false
    danhMucApi.khoaCongKhai().then(k => { if (!huy) setDs(k) }).catch(e => { if (!huy) setLoi(layThongBaoLoi(e)) })
    return () => { huy = true }
  }, [])
  return <Khung tieuDe="Chuyên khoa của bệnh viện">
    {loi || (ds === null ? <Loading /> : !ds.length ? 'Chưa có chuyên khoa.' : ds.map(k =>
      <Box key={k.id} sx={{ mb: 1 }}>
        <DiToi url={`/tim-bac-si?khoaId=${k.id}`} onDong={onDong}>{k.tenKhoa}</DiToi>
        {k.moTa && <Typography variant="body2">{k.moTa}</Typography>}
      </Box>))}
  </Khung>
}

function Khung({ tieuDe, children }: { tieuDe: string; children: ReactNode }) {
  return (
    <Paper variant="outlined" sx={{ mt: 1, p: 1.25, maxWidth: '92%' }}>
      <Typography variant="subtitle2" sx={{ mb: 0.75 }}>
        {tieuDe}
      </Typography>
      {children}
    </Paper>
  )
}

function DiToi({ url, onDong, children }: { url: string; onDong: () => void; children: ReactNode }) {
  const navigate = useNavigate()
  return (
    <Button
      size="small"
      variant="outlined"
      sx={{ mt: 1, bgcolor: '#fff' }}
      onClick={() => {
        onDong()
        navigate(url)
      }}
    >
      {children}
    </Button>
  )
}

/**
 * Bắt đầu luồng đặt khám có sẵn với bác sĩ của thẻ, đánh dấu kênh CHATBOT (BR-09, BR-23). Chỉ đi thẳng tới chọn ngày khi
 * hồ sơ của đơn đang lưu trùng hồ sơ của phiên chat; còn lại bỏ hồ sơ cũ (có thể của lượt đặt khác) và qua bước chọn hồ sơ.
 */
function useDatVoiBacSi(onDong: () => void, hoSoPhien: number | null, hoSoDat?: HoSo) {
  const navigate = useNavigate()
  const { enqueueSnackbar } = useSnackbar()
  return async (bacSiId: number) => {
    try {
      const bacSi = await nguoiDungApi.bacSi(bacSiId)
      const cu = docDon()
      const cungHoSo = hoSoPhien !== null && cu.hoSoId === hoSoPhien
      const don = ghiDon(
        cungHoSo
          ? { bacSi, kenhDat: 'CHATBOT', chon: cu.bacSi?.id === bacSi.id ? cu.chon : [] }
          : { bacSi, kenhDat: 'CHATBOT', hoSoId: hoSoDat?.id ?? null, hoTen: hoSoDat?.hoTen ?? null, chon: [] },
      )
      onDong()
      navigate(don.hoSoId ? '/dat-kham/chon-ngay' : '/dat-kham/chon-ho-so', { state: { daChonBacSi: true } satisfies TiepTucDatKham })
    } catch (e) {
      enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
    }
  }
}

function TheLich({ lich, dat }: { lich: LichTrongThe[]; dat: (id: number) => Promise<void> }) {
  return (
    <Khung tieuDe="Lịch còn chỗ">
      <Stack spacing={1}>
        {lich.map((l) => (
          <Stack key={l.lichKhamId} direction="row" spacing={1} sx={{ alignItems: 'center' }}>
            <Box sx={{ flex: 1, minWidth: 0 }}>
              <Typography variant="body2" sx={{ fontWeight: 600 }}>
                {l.tenBacSi}
              </Typography>
              <Typography variant="caption" color="text.secondary" component="div">
                {hienNgay(l.ngay)} · {TEN_BUOI[l.buoi]} · {l.tenKhoa} · còn {l.soChoCon} chỗ · {dinhDangTien(l.gia)}
              </Typography>
            </Box>
            <Button size="small" variant="contained" startIcon={<EventAvailableRoundedIcon />} onClick={() => void dat(l.bacSiId)}>
              Đặt lịch này
            </Button>
          </Stack>
        ))}
      </Stack>
    </Khung>
  )
}

const TIEU_DE: Record<MucThongTin, string> = {
  LICH_SAP_TOI: 'Lịch khám sắp tới',
  THANH_TOAN_KHAM: 'Thanh toán khám gần nhất',
  PHIEU_KHAM: 'Phiếu khám gần nhất',
  DON_THUOC: 'Đơn thuốc gần nhất (nguyên văn của bác sĩ)',
  NHAC_THUOC: 'Nhắc uống thuốc',
  LICH_SU_KHAM: 'Lần khám gần nhất',
}
const TRANG: Record<MucThongTin, string> = {
  LICH_SAP_TOI: '/tai-khoan/phieu-kham',
  THANH_TOAN_KHAM: '/tai-khoan/phieu-kham',
  PHIEU_KHAM: '/tai-khoan/phieu-kham',
  DON_THUOC: '/tai-khoan/lich-su-kham',
  NHAC_THUOC: '/tai-khoan/nhac-thuoc',
  LICH_SU_KHAM: '/tai-khoan/lich-su-kham',
}

function TheThongTin({ muc, hoSoId, onDong }: { muc: MucThongTin; hoSoId: number; onDong: () => void }) {
  const { enqueueSnackbar } = useSnackbar()
  const [noiDung, setNoiDung] = useState<ReactNode | null>(null)

  useEffect(() => {
    let huy = false
    const tai = async (): Promise<ReactNode> => {
      if (muc === 'THANH_TOAN_KHAM') {
        const phieu = await lichKhamApi.phieuCuaHoSo(hoSoId)
        const ids = [...new Set(phieu.map(p => p.giaoDichId).filter(id => id > 0))].sort((a, b) => b - a).slice(0, 3)
        if (!ids.length) return 'Hồ sơ chưa có giao dịch đặt khám.'
        return Promise.all(ids.map(async id => {
          try {
            const gd = await vienPhiApi.giaoDich(id)
            return <Typography key={id} variant="body2">Giao dịch #{id} · {dinhDangTien(gd.tongTien)} · {TEN_TRANG_THAI_GD[gd.trangThai]}</Typography>
          } catch {
            return <Typography key={id} variant="body2">Giao dịch #{id} · Chưa tra được trạng thái.</Typography>
          }
        }))
      }
      if (muc === 'PHIEU_KHAM' || muc === 'LICH_SAP_TOI') {
        const phieu = await lichKhamApi.phieuCuaHoSo(hoSoId)
        const ds = (muc === 'PHIEU_KHAM' ? phieu : phieu
          .filter(p => p.ngay >= ngayISO(new Date()) && (p.trangThai === 'DA_XAC_NHAN' || p.trangThai === 'CHO_THANH_TOAN'))
          .sort((a,b) => (a.ngay + a.gioBatDau).localeCompare(b.ngay + b.gioBatDau))).slice(0, 3)
        if (!ds.length && muc === 'LICH_SAP_TOI') return 'Hồ sơ chưa có lịch khám sắp tới.'
        return ds.length === 0 ? 'Chưa có phiếu khám.' : ds.map((p) => (
          <Stack key={p.id} direction="row" spacing={1} sx={{ alignItems: 'center', mb: 0.5 }}>
            <Typography variant="body2" sx={{ flex: 1 }}>
              {hienNgay(p.ngay)} {p.gioBatDau || TEN_BUOI[p.buoi]} · {p.tenKhoa} · STT {p.soThuTu > 0 ? p.soThuTu : '—'} · {p.maPhieu}
            </Typography>
            <Chip size="small" label={TEN_TRANG_THAI_PHIEU[p.trangThai]} color={MAU_TRANG_THAI_PHIEU[p.trangThai]} />
          </Stack>
        ))
      }
      if (muc === 'NHAC_THUOC') {
        const ds = (await hoSoBenhAnApi.nhacThuoc(hoSoId)).slice(0, 3)
        return ds.length === 0 ? 'Chưa bật nhắc uống thuốc nào.' : ds.map((n) => (
          <Typography key={n.id} variant="body2">
            {n.tenThuoc} · từ {hienNgay(n.ngayBatDau)} · còn {n.soLuongConLai}/{n.tongSoLuong}
          </Typography>
        ))
      }
      const lichSu = await hoSoBenhAnApi.lichSu(hoSoId)
      if (muc === 'LICH_SU_KHAM') {
        return lichSu.length === 0 ? 'Chưa có lần khám nào.' : lichSu.slice(0, 3).map((l) => (
          <Typography key={l.benhAnId} variant="body2">
            {hienNgay(l.ngayKham)} · {l.tenKhoa ?? '—'} · {l.tenBacSi ?? '—'}
            {l.ngayTaiKham ? ` · tái khám ${hienNgay(l.ngayTaiKham)}` : ''}
          </Typography>
        ))
      }
      for (const l of lichSu) {
        const ba: BenhAn = await hoSoBenhAnApi.benhAnCuaToi(l.benhAnId)
        if (ba.donThuoc && ba.donThuoc.thuoc.length > 0) {
          return (
            <>
              <Typography variant="caption" color="text.secondary">
                Khám ngày {hienNgay(ba.ngayKham)} · {ba.tenBacSi ?? ''}
              </Typography>
              <BangDonThuoc don={ba.donThuoc} />
            </>
          )
        }
      }
      return 'Chưa có đơn thuốc nào.'
    }
    tai()
      .then((n) => !huy && setNoiDung(n))
      .catch((e) => {
        if (!huy) setNoiDung('Không tải được dữ liệu.')
        enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' })
      })
    return () => {
      huy = true
    }
  }, [muc, hoSoId, enqueueSnackbar])

  return (
    <Khung tieuDe={TIEU_DE[muc]}>
      {noiDung === null ? <Loading /> : typeof noiDung === 'string' ? <Typography variant="body2">{noiDung}</Typography> : noiDung}
      <DiToi url={TRANG[muc]} onDong={() => { nhoHoSoDangChon(hoSoId); onDong() }}>
        Xem tất cả
      </DiToi>
    </Khung>
  )
}

function TheTheoDoi({ d, dat }: {
  d: Extract<KieuThe, { loai: 'THEO_DOI' }>['duLieu']
  dat: (id: number) => Promise<void>
}) {
  const tong = d.daUong + d.boQua + d.chuaXacNhan
  const tyLe = tong === 0 ? null : Math.round((d.daUong * 100) / tong)
  return (
    <Khung tieuDe="Theo dõi sức khỏe">
      <Typography variant="body2">Uống thuốc 7 ngày qua: {tyLe === null ? 'chưa có lời nhắc' : `${d.daUong}/${tong} lần (${tyLe}%)`}</Typography>
      {tyLe !== null && (
        <LinearProgress variant="determinate" value={tyLe} color={tyLe >= 80 ? 'success' : 'warning'} sx={{ my: 0.75, height: 6, borderRadius: 3 }} />
      )}
      <Typography variant="body2">Lần khám gần nhất: {hienNgay(d.ngayKhamGanNhat)}</Typography>
      <Typography variant="body2" color={d.quaHanTaiKham ? 'error' : 'text.primary'}>
        Tái khám: {d.ngayTaiKham ? `${hienNgay(d.ngayTaiKham)}${d.quaHanTaiKham ? ' (đã qua)' : ''}` : 'chưa hẹn'}
        {d.tenKhoa ? ` · khoa ${d.tenKhoa}` : ''}
      </Typography>
      {d.bacSiId !== null && d.ngayTaiKham && (
        <Button size="small" variant="contained" sx={{ mt: 1 }} startIcon={<EventAvailableRoundedIcon />} onClick={() => void dat(d.bacSiId!)}>
          Tìm lịch tái khám
        </Button>
      )}
    </Khung>
  )
}

/** Danh sách hồ sơ lấy bằng API có sẵn — thẻ không chứa họ tên. */
function TheChonHoSo({ onChon }: { onChon: (hoSoId: number) => void }) {
  const { enqueueSnackbar } = useSnackbar()
  const [ds, setDs] = useState<HoSo[] | null>(null)
  useEffect(() => {
    nguoiDungApi.hoSo().then(setDs).catch((e) => enqueueSnackbar(layThongBaoLoi(e), { variant: 'error' }))
  }, [enqueueSnackbar])
  return (
    <Khung tieuDe="Chọn hồ sơ">
      {ds === null ? (
        <Loading />
      ) : (
        <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 1 }}>
          {ds.map((h) => (
            <Chip key={h.id} label={h.hoTen} onClick={() => onChon(h.id)} color="primary" variant="outlined" />
          ))}
        </Stack>
      )}
    </Khung>
  )
}
