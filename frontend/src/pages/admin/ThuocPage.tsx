import AddRoundedIcon from '@mui/icons-material/AddRounded'
import Button from '@mui/material/Button'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import BangQuanLy from '../../components/General/BangQuanLy'
import ChipDaXoa from '../../components/General/ChipDaXoa'
import { thaoTacXoa, useDanhSachPhanTrang } from '../../hooks/useDanhSachPhanTrang'
import { useFormQuanLy } from '../../hooks/useFormQuanLy'
import DialogConfirm from '../../components/General/DialogConfirm'
import DialogForm from '../../components/General/DialogForm'
import PageHeader from '../../components/General/PageHeader'
import { danhMucApi, TEN_DON_VI, type LuuThuoc, type Thuoc } from '../../services/danhMuc'
import { GRADIENT } from '../../theme'
import { dinhDangTien } from '../../utils/dinhDang'

const TRONG: LuuThuoc = { tenThuoc: '', gia: '', soLuong: '', donVi: 'VIEN' }

/** FR-AD-07: danh mục thuốc (BR-18: chỉ kê, không bán — số lượng không bị trừ khi kê). */
export default function ThuocPage() {
  const ds = useDanhSachPhanTrang(danhMucApi.timThuoc)
  const { form, g, daGui, mo, dong, sua, luu, xacNhan, setXacNhan, doiTrangThai } = useFormQuanLy<Thuoc, LuuThuoc>({
    trong: TRONG,
    tuBanGhi: (t) => ({ tenThuoc: t.tenThuoc, gia: t.gia, soLuong: t.soLuong, donVi: t.donVi }),
    hopLe: (x) => Boolean(x.tenThuoc.trim()) && x.gia !== '' && x.soLuong !== '',
    tao: danhMucApi.taoThuoc,
    sua: danhMucApi.suaThuoc,
    xoa: danhMucApi.xoaThuoc,
    khoiPhuc: danhMucApi.khoiPhucThuoc,
    lamMoi: ds.lamMoi,
    thongBaoLuu: () => 'Đã lưu thuốc',
  })
  const so = (v: string) => (v === '' ? '' : Number(v))

  return (
    <>
      <PageHeader
        tieuDe="Quản lý thuốc"
        hanhDong={
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => mo(null)} sx={{ background: GRADIENT.nut, fontWeight: 700 }}>
            Thêm
          </Button>
        }
      />
      <BangQuanLy
        ds={ds}
        khoa={(t) => t.id}
        goiYTim="Tìm theo tên thuốc"
        cot={[
          { nhan: 'Tên thuốc', hien: (t) => <b>{t.tenThuoc}</b> },
          { nhan: 'Đơn vị', hien: (t) => TEN_DON_VI[t.donVi] },
          { nhan: 'Giá', hien: (t) => dinhDangTien(t.gia) },
          { nhan: 'Số lượng', hien: (t) => t.soLuong, anDuoi: 'md' },
          { nhan: 'Trạng thái', hien: (t) => <ChipDaXoa daXoa={t.daXoa} /> },
        ]}
        thaoTac={[{ nhan: () => 'Sửa', onChon: mo }, thaoTacXoa<Thuoc>(setXacNhan)]}
      />
      <DialogForm mo={Boolean(form)} tieuDe={form?.banGhi ? 'Cập nhật thuốc' : 'Thêm thuốc'} nutXacNhan="Lưu" onDong={dong} onXacNhan={luu}>
        {g && (
          <Stack spacing={2.5} sx={{ pt: 1 }}>
            <TextField label="Tên thuốc" required value={g.tenThuoc} onChange={(e) => sua({ tenThuoc: e.target.value })} error={daGui && !g.tenThuoc.trim()} />
            <TextField select label="Đơn vị" value={g.donVi} onChange={(e) => sua({ donVi: e.target.value as LuuThuoc['donVi'] })}>
              {Object.entries(TEN_DON_VI).map(([k, v]) => (
                <MenuItem key={k} value={k}>{v}</MenuItem>
              ))}
            </TextField>
            <TextField label="Giá (đồng)" type="number" required value={g.gia} onChange={(e) => sua({ gia: so(e.target.value) })} error={daGui && g.gia === ''} />
            <TextField label="Số lượng" type="number" required value={g.soLuong} onChange={(e) => sua({ soLuong: so(e.target.value) })} error={daGui && g.soLuong === ''} />
          </Stack>
        )}
      </DialogForm>
      <DialogConfirm
        mo={Boolean(xacNhan)}
        tieuDe={xacNhan?.daXoa ? 'Khôi phục thuốc' : 'Xóa thuốc'}
        noiDung={`${xacNhan?.daXoa ? 'Khôi phục' : 'Xóa'} thuốc "${xacNhan?.tenThuoc}"?`}
        mauNguyHiem={!xacNhan?.daXoa}
        onDong={() => setXacNhan(null)}
        onXacNhan={doiTrangThai}
      />
    </>
  )
}
