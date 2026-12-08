import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { KHOA_HO_TEN, KHOA_TOKEN } from '../services/api'
import { AuthContext, type AuthState } from './AuthContext'
import { giaiMaToken } from './jwt'

function docLocalStorage(khoa: string): string | null {
  try {
    return localStorage.getItem(khoa)
  } catch {
    return null
  }
}

function docToken(): string | null {
  const token = docLocalStorage(KHOA_TOKEN)
  return giaiMaToken(token) ? token : null
}

/** Giữ token (localStorage) và vai trò đọc từ claim JWT (frontend.md mục 6). */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState(docToken)
  const [hoTen, setHoTen] = useState<string | null>(() => docLocalStorage(KHOA_HO_TEN))

  useEffect(() => {
    function dongBoPhien(suKien: StorageEvent) {
      if (suKien.storageArea !== localStorage
        || (suKien.key !== null && suKien.key !== KHOA_TOKEN && suKien.key !== KHOA_HO_TEN)) return
      const tokenMoi = docToken()
      setToken(tokenMoi)
      setHoTen(tokenMoi ? docLocalStorage(KHOA_HO_TEN) : null)
    }

    window.addEventListener('storage', dongBoPhien)
    return () => window.removeEventListener('storage', dongBoPhien)
  }, [])

  const dangNhap = useCallback((tokenMoi: string, hoTenMoi: string) => {
    try {
      localStorage.setItem(KHOA_TOKEN, tokenMoi)
      localStorage.setItem(KHOA_HO_TEN, hoTenMoi)
    } catch {
      // trình duyệt chặn localStorage: vẫn đăng nhập trong phiên hiện tại
    }
    setToken(tokenMoi)
    setHoTen(hoTenMoi)
    return giaiMaToken(tokenMoi)
  }, [])

  const dangXuat = useCallback(() => {
    try {
      localStorage.removeItem(KHOA_TOKEN)
      localStorage.removeItem(KHOA_HO_TEN)
    } catch {
      // bỏ qua
    }
    setToken(null)
    setHoTen(null)
  }, [])

  const value = useMemo<AuthState>(
    () => ({ token, thongTin: giaiMaToken(token), hoTen, dangNhap, dangXuat }),
    [token, hoTen, dangNhap, dangXuat],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
