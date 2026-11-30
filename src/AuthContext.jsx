import { createContext, useContext, useEffect, useState } from 'react';
import { api } from './api';

// Context berisi user yang sedang login dan aksi autentikasi, dipakai seluruh aplikasi.
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true); // true selama cek sesi awal (/me)

  // Saat pertama dimuat, tanyakan ke server apakah masih ada sesi (cookie).
  useEffect(() => {
    api('/api/auth/me')
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  }, []);

  // Login; bila akun memakai 2FA, user belum dianggap masuk sampai OTP diverifikasi.
  const login = async (email, password) => {
    const u = await api('/api/auth/login', { method: 'POST', body: { email, password } });
    setUser(u.two_factor_required ? null : u);
    return u;
  };

  // Register lalu langsung login (sesuai alur: setelah daftar user langsung masuk).
  const register = async (data) => {
    await api('/api/auth/register', { method: 'POST', body: data });
    return login(data.email, data.password);
  };

  // Keluar; user dikosongkan walaupun permintaan ke server gagal.
  const logout = async () => {
    try {
      await api('/api/auth/logout', { method: 'POST' });
    } finally {
      setUser(null);
    }
  };

  // Simpan profil lalu perbarui user lokal; penanda sesi login dipertahankan.
  const updateProfile = async (data) => {
    const updated = await api('/api/account/profile', { method: 'PUT', body: data });
    setUser(current => ({ ...updated, login_event: updated.login_event || current?.login_event }));
    return updated;
  };

  // Verifikasi OTP 2FA; bila hasilnya memuat user, berarti login selesai.
  const verifyTwoFactor = async (otp) => {
    const result = await api('/api/auth/two-factor/verify', { method: 'POST', body: { otp } });
    if (result.user) setUser(result.user);
    return result;
  };

  // Ambil ulang data user, misalnya setelah status KYC berubah.
  const refreshUser = async () => {
    const updated = await api('/api/auth/me');
    setUser(updated);
    return updated;
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, updateProfile, verifyTwoFactor, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

// Hook untuk membaca context autentikasi.
// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  return useContext(AuthContext);
}
