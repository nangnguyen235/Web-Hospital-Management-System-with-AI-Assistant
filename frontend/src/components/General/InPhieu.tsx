import PrintRoundedIcon from '@mui/icons-material/PrintRounded'
import Button from '@mui/material/Button'
import { createRoot } from 'react-dom/client'
import { flushSync } from 'react-dom'
import type { ReactNode } from 'react'
import { BRAND } from '../../config/brand'
import type { BenhAn, XetNghiem } from '../../services/hoSoBenhAn'
import type { Phieu } from '../../services/lichKham'
import { TEN_DON_VI, type DonViThuoc } from '../../services/danhMuc'
import { hienNgay } from '../../utils/dinhDang'

function NutIn({ nhan, children }: { nhan: string; children: ReactNode }) {
  const inTrang = () => {
    const host = document.createElement('div')
    host.id = 'ban-in'
    document.body.append(host)
    const root = createRoot(host)
    try {
      flushSync(() => root.render(<>
        <style>{`
          #ban-in { display: none }
          @media print {
            body > :not(#ban-in) { display: none !important }
            body, html { height: auto !important; overflow: visible !important }
            #ban-in { display: block; font: 12pt/1.5 Arial, sans-serif; color: black; overflow-wrap: anywhere }
            #ban-in article + article { break-before: page }
            #ban-in h2, #ban-in header { text-align: center; margin: 6mm 0 }
            #ban-in strong { display: block; text-align: center; font-size: 34pt; border: 1px solid }
            #ban-in section { break-inside: avoid; border-top: 1px dashed; padding: 3mm 0; white-space: pre-line }
          }
        `}</style>
        {children}
      </>))
      window.print()
    } finally {
      root.unmount()
      host.remove()
    }
  }
  return <Button size="small" startIcon={<PrintRoundedIcon />} onClick={inTrang}>{nhan}</Button>
}

type Ve = Pick<Phieu, 'hoTen' | 'tenPhong' | 'maPhieu' | 'ngay' | 'soThuTu'> & Partial<Phieu>

export function InPhieuKham({ p }: { p: Ve }) {
  if (p.soThuTu <= 0 || (p.trangThai && !['DA_XAC_NHAN', 'DA_TIEP_NHAN'].includes(p.trangThai))) return null
  return <NutIn nhan="In phiếu khám">
    <article>
      <header>{BRAND.tenDayDu}</header>
      <h2>PHIẾU KHÁM · {p.tenPhong}</h2>
      <strong>STT {p.soThuTu}</strong>
      <p>{p.hoTen} · Mã phiếu {p.maPhieu}</p>
      <p>Ngày khám {hienNgay(p.ngay)} {p.gioBatDau && `· ${p.gioBatDau} – ${p.gioKetThuc}`}</p>
      <p>{[p.tenKhoa, p.tenDichVu, p.tenBacSi].filter(Boolean).join(' · ')}</p>
    </article>
  </NutIn>
}

export function InXetNghiem({ ds, hoTen }: { ds: XetNghiem[]; hoTen?: string }) {
  const nhom = new Map<string, XetNghiem[]>()
  for (const x of ds) {
    const key = [x.benhAnId, x.ngay, x.phongId].join('/')
    const phong = nhom.get(key) ?? []
    phong.push(x)
    nhom.set(key, phong)
  }
  if (!ds.length) return null
  return <NutIn nhan={ds.length === 1 ? 'In phiếu xét nghiệm' : `In phiếu theo phòng (${nhom.size})`}>
    {[...nhom].map(([key, xs]) => (
      <article key={key}>
        <header>{BRAND.tenDayDu}</header>
        <h2>PHIẾU XÉT NGHIỆM · {xs[0].tenPhong}</h2>
        <strong>STT {xs.map(x => x.soThuTu).join(', ')}</strong>
        <p>{hoTen || xs[0].hoTen} · {hienNgay(xs[0].ngay)}</p>
        {xs.map(x => <section key={x.id}>
          <b>Số {x.soThuTu} · {x.tenDichVu}</b>
          <div>Mã xét nghiệm {x.maXetNghiem}</div>
          {x.ghiChu}
        </section>)}
      </article>
    ))}
  </NutIn>
}

export function InDonThuoc({ ba }: { ba: BenhAn }) {
  const don = ba.donThuoc
  if (!don?.thuoc.length) return null
  return <NutIn nhan="In đơn thuốc">
    <article>
      <header>{BRAND.tenDayDu}</header>
      <h2>ĐƠN THUỐC · {don.maDonThuoc}</h2>
      <p>{ba.hoTen} · Sinh ngày {hienNgay(ba.ngaySinh)} · {ba.maBenhNhan}</p>
      <p>Ngày khám {hienNgay(ba.ngayKham)} · {ba.tenKhoa}</p>
      <p>Chẩn đoán: {ba.chanDoan || '—'}</p>
      {don.thuoc.map((d, i) => {
        const dv = TEN_DON_VI[d.donVi as DonViThuoc] ?? d.donVi
        const buoi = [d.sang && 'sáng', d.trua && 'trưa', d.chieu && 'chiều', d.toi && 'tối'].filter(Boolean).join(', ')
        return <section key={d.id}>
          <b>{i + 1}. {d.tenThuoc} · {d.soLuong} {dv}</b>
          <div>{d.soLuongMoiLan} {dv}/lần · {d.soLanMoiNgay} lần/ngày · {d.soNgay} ngày {buoi && `(${buoi})`}</div>
          {d.huongDan}
        </section>
      })}
      {ba.ngayTaiKham && <p>Tái khám {hienNgay(ba.ngayTaiKham)}</p>}
      <section style={{ textAlign: 'right' }}>Bác sĩ kê đơn<br />{ba.tenBacSi}</section>
    </article>
  </NutIn>
}
