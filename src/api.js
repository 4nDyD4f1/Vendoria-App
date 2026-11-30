// Backend dipanggil lewat proxy Vite (/api -> localhost:8080), jadi same-origin dan cookie sesi ikut otomatis.
// Isi VITE_API_URL hanya bila frontend & backend beda origin (backend sudah mengizinkan credentials via CORS).
const BASE = import.meta.env.VITE_API_URL ?? '';
// Menyusun URL lengkap ke backend, misalnya untuk gambar.
export const apiUrl = path => BASE + path;

// Error dari API yang membawa status HTTP, kode, dan pesan per field.
export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || 'Terjadi kesalahan. Coba lagi.');
    this.status = status;
    this.code = body?.code;
    this.verification = body?.status_verifikasi;
    this.errors = body?.errors ?? {}; // { field: pesan } untuk 400 validasi
  }
}

// Satu pintu untuk semua panggilan backend.
export async function api(path, { method = 'GET', body, headers } = {}) {
  // FormData (unggah berkas) dikirim apa adanya agar browser mengisi Content-Type sendiri.
  const multipart = body instanceof FormData;
  let res;
  try {
    res = await fetch(BASE + path, {
      method,
      // Kirim cookie sesi.
      credentials: 'include',
      headers: headers || body && !multipart ? { ...(body && !multipart ? { 'Content-Type': 'application/json' } : {}), ...headers } : undefined,
      body: multipart ? body : body ? JSON.stringify(body) : undefined,
    });
  // fetch hanya melempar bila jaringan gagal; ubah menjadi pesan yang mudah dimengerti.
  } catch {
    throw new ApiError(0, { message: 'Tidak dapat terhubung ke server. Periksa koneksi Anda.' });
  }
  // 204 tidak punya body; respons yang bukan JSON dianggap null.
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) throw new ApiError(res.status, data);
  return data;
}
