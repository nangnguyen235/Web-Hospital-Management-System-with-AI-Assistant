const KHOA = 'thehos_ho_so_dang_chon'

export function docHoSoDangChon() {
  try { return Number(sessionStorage.getItem(KHOA)) || null } catch { return null }
}

export function nhoHoSoDangChon(id: number | null) {
  try {
    if (id === null) sessionStorage.removeItem(KHOA)
    else sessionStorage.setItem(KHOA, String(id))
  } catch { /* Trình duyệt có thể chặn sessionStorage. */ }
}
