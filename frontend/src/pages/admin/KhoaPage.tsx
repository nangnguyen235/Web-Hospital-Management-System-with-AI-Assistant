import AddRoundedIcon from '@mui/icons-material/AddRounded'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import BangQuanLy from '../../components/General/BangQuanLy'
import ChipDaXoa from '../../components/General/ChipDaXoa'
import DialogConfirm from '../../components/General/DialogConfirm'
import DialogForm from '../../components/General/DialogForm'
import PageHeader from '../../components/General/PageHeader'
import { thaoTacXoa, useDanhSachPhanTrang } from '../../hooks/useDanhSachPhanTrang'
import { useFormQuanLy } from '../../hooks/useFormQuanLy'
import { danhMucApi, type Khoa, type LuuKhoa } from '../../services/danhMuc'
import { GRADIENT } from '../../theme'

const FORM_TRONG: LuuKhoa = { tenKhoa: '', moTa: '', tuKhoaTrieuChung: '' }

/** Chữ dài một dòng, cắt bằng dấu … trong ô bảng. */
const motDong = (chu: string | null | undefined, rong: number) => (
  <Typography variant="body2" noWrap sx={{ maxWidth: rong }}>
    {chu || '—'}
  </Typography>
)

/**
 * TRANG MẪU danh mục Admin kiểu TheDuck (FR-AD-04): tiêu đề + nút Thêm, `BangQuanLy` (ô tìm kiếm, bảng, phân trang,
 * menu ⋮ sửa/xóa/khôi phục), DialogForm thêm/sửa, DialogConfirm. Các trang Phòng, Dịch vụ, Thuốc làm theo mẫu này.
 */
export default function KhoaPage() {
  const ds = useDanhSachPhanTrang(danhMucApi.timKhoa)
  const { form, g, daGui, dangGui, mo, dong, sua, luu, xacNhan, setXacNhan, doiTrangThai } = useFormQuanLy<Khoa, LuuKhoa>({
    trong: FORM_TRONG,
    tuBanGhi: (k) => ({ tenKhoa: k.tenKhoa, moTa: k.moTa ?? '', tuKhoaTrieuChung: k.tuKhoaTrieuChung ?? '' }),
    hopLe: (x) => Boolean(x.tenKhoa.trim()),
    tao: danhMucApi.taoKhoa,
    sua: danhMucApi.suaKhoa,
    xoa: danhMucApi.xoaKhoa,
    khoiPhuc: danhMucApi.khoiPhucKhoa,
    lamMoi: ds.lamMoi,
    thongBaoLuu: (laSua) => (laSua ? 'Đã cập nhật khoa' : 'Đã thêm khoa'),
    thongBaoDoiTrangThai: (daXoa) => (daXoa ? 'Đã khôi phục khoa' : 'Đã xóa khoa'),
  })

  const thieuTen = daGui && !g?.tenKhoa.trim()

  return (
    <>
      <PageHeader
        tieuDe="Quản lý khoa"
        hanhDong={
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => mo(null)} sx={{ background: GRADIENT.nut, fontWeight: 700 }}>
            Thêm
          </Button>
        }
      />
      <BangQuanLy
        ds={ds}
        khoa={(k) => k.id}
        goiYTim="Tìm theo tên khoa"
        cot={[
          { nhan: 'Tên khoa', hien: (k) => <b>{k.tenKhoa}</b> },
          { nhan: 'Mô tả', hien: (k) => motDong(k.moTa, 320), anDuoi: 'md' },
          { nhan: 'Từ khóa triệu chứng (AI)', hien: (k) => motDong(k.tuKhoaTrieuChung, 260), anDuoi: 'lg' },
          { nhan: 'Trạng thái', hien: (k) => <ChipDaXoa daXoa={k.daXoa} /> },
        ]}
        thaoTac={[{ nhan: () => 'Sửa', onChon: mo }, thaoTacXoa<Khoa>(setXacNhan)]}
      />

      <DialogForm
        mo={Boolean(form)}
        tieuDe={form?.banGhi ? 'Cập nhật khoa' : 'Thêm khoa'}
        nutXacNhan={form?.banGhi ? 'Cập nhật' : 'Thêm'}
        dangGui={dangGui}
        onDong={dong}
        onXacNhan={luu}
      >
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          <TextField
            label="Tên khoa"
            required
            autoFocus
            value={g?.tenKhoa ?? ''}
            onChange={(e) => sua({ tenKhoa: e.target.value })}
            error={thieuTen}
            helperText={thieuTen ? 'Tên khoa là bắt buộc' : ' '}
            slotProps={{ htmlInput: { maxLength: 100 } }}
          />
          <TextField label="Mô tả" multiline minRows={3} value={g?.moTa ?? ''} onChange={(e) => sua({ moTa: e.target.value })} />
          <TextField
            label="Từ khóa triệu chứng"
            multiline
            minRows={2}
            helperText="Ngăn cách bằng dấu phẩy — chatbot AI dùng để gợi ý khoa (BR-23)"
            value={g?.tuKhoaTrieuChung ?? ''}
            onChange={(e) => sua({ tuKhoaTrieuChung: e.target.value })}
          />
        </Stack>
      </DialogForm>

      <DialogConfirm
        mo={Boolean(xacNhan)}
        tieuDe={xacNhan?.daXoa ? 'Khôi phục khoa' : 'Xóa khoa'}
        noiDung={
          xacNhan?.daXoa
            ? `Khôi phục khoa "${xacNhan.tenKhoa}"? Khoa sẽ hiện lại khi chọn mới.`
            : `Xóa khoa "${xacNhan?.tenKhoa}"? Khoa sẽ không hiện khi chọn mới, dữ liệu cũ vẫn giữ nguyên.`
        }
        nutXacNhan={xacNhan?.daXoa ? 'Khôi phục' : 'Xóa'}
        mauNguyHiem={!xacNhan?.daXoa}
        onDong={() => setXacNhan(null)}
        onXacNhan={doiTrangThai}
      />
    </>
  )
}
