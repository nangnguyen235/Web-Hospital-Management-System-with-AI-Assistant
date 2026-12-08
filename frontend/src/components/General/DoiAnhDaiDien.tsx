import PhotoCameraRoundedIcon from '@mui/icons-material/PhotoCameraRounded'
import Avatar from '@mui/material/Avatar'
import Badge from '@mui/material/Badge'
import CircularProgress from '@mui/material/CircularProgress'
import IconButton from '@mui/material/IconButton'
import Tooltip from '@mui/material/Tooltip'
import { useSnackbar } from 'notistack'
import { useEffect, useRef, useState, type ChangeEvent } from 'react'
import { layThongBaoLoi } from '../../services/api'
import { ANH_HOP_LE, kiemTraAnh, nguoiDungApi } from '../../services/nguoiDung'

interface Props {
  /** Presigned URL hiện tại (null = chưa có ảnh, hiện chữ cái đầu). */
  url: string | null
  chu: string
  kichThuoc?: number
  /** Gửi ảnh lên backend → R2, trả Presigned URL mới. */
  onTaiLen: (file: File) => Promise<string>
  onDaDoi?: (url: string) => void
}

/** Avatar + nút máy ảnh để đổi ảnh (≤ 2 MB, jpg/png/webp — cloudflare-r2.md mục 2). */
export default function DoiAnhDaiDien({ url, chu, kichThuoc = 48, onTaiLen, onDaDoi }: Props) {
  const { enqueueSnackbar } = useSnackbar()
  const input = useRef<HTMLInputElement>(null)
  const [dangTai, setDangTai] = useState(false)
  const [anhMoi, setAnhMoi] = useState<string | null>(null)

  const chon = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = '' // cho phép chọn lại đúng tệp vừa chọn
    if (!file) return
    const loi = kiemTraAnh(file)
    if (loi) {
      enqueueSnackbar(loi, { variant: 'error' })
      return
    }
    setDangTai(true)
    try {
      const urlMoi = await onTaiLen(file)
      setAnhMoi(urlMoi)
      onDaDoi?.(urlMoi)
      enqueueSnackbar('Đã cập nhật ảnh đại diện', { variant: 'success' })
    } catch (err) {
      enqueueSnackbar(layThongBaoLoi(err), { variant: 'error' })
    } finally {
      setDangTai(false)
    }
  }

  return (
    <>
      <Badge
        overlap="circular"
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        badgeContent={
          <Tooltip title="Đổi ảnh (jpg, png, webp ≤ 2 MB)">
            <span>
              <IconButton
                size="small"
                onClick={() => input.current?.click()}
                disabled={dangTai}
                aria-label="Đổi ảnh đại diện"
                sx={{ bgcolor: '#fff', border: '1px solid', borderColor: 'divider', p: 0.4, '&:hover': { bgcolor: '#f0f4f8' } }}
              >
                {dangTai ? <CircularProgress size={14} /> : <PhotoCameraRoundedIcon sx={{ fontSize: 14 }} />}
              </IconButton>
            </span>
          </Tooltip>
        }
      >
        <Avatar src={anhMoi ?? url ?? undefined} sx={{ width: kichThuoc, height: kichThuoc, bgcolor: 'secondary.main' }}>
          {chu}
        </Avatar>
      </Badge>
      <input ref={input} type="file" hidden accept={ANH_HOP_LE.join(',')} onChange={chon} data-testid="chon-anh" />
    </>
  )
}

/** Ảnh của tài khoản đang đăng nhập: lấy URL từ `/toi`, đổi qua `PUT /toi/anh-dai-dien`. */
export function AnhCuaToi({ chu, kichThuoc }: { chu: string; kichThuoc?: number }) {
  const [url, setUrl] = useState<string | null>(null)

  useEffect(() => {
    let huy = false
    nguoiDungApi
      .toi()
      .then((t) => {
        if (!huy) setUrl(t.anhDaiDienUrl)
      })
      .catch(() => undefined) // không lấy được thì hiện chữ cái đầu
    return () => {
      huy = true
    }
  }, [])

  return <DoiAnhDaiDien url={url} chu={chu} kichThuoc={kichThuoc} onTaiLen={nguoiDungApi.capNhatAnhDaiDien} />
}
