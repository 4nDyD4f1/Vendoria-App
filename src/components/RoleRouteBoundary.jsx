import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../AuthContext';
import { authDestination } from '../authDestination';
import Skeleton from './Skeleton';

// Resolve the session before mounting a page outside the user's workspace.
// Menjaga agar tiap peran tetap berada di areanya.
export default function RoleRouteBoundary({ children }) {
  const { user, loading } = useAuth();
  const { pathname } = useLocation();
  if (loading) return <Skeleton variant="page" label="Memuat akun..." />;

  // Yang sudah login tidak perlu melihat halaman masuk/daftar.
  if (user && /^\/(login|register)\/?$/i.test(pathname)) return <Navigate to={authDestination(user.role)} replace />;

  // Halaman OTP milik semua peran, juga saat sudah login (ubah 2FA / buat kata sandi).
  if (/^\/two-factor-verification\/?$/i.test(pathname)) return children;

  // Admin hanya boleh berada di /admin.
  if (user?.role === 'admin' && !/^\/admin(?:\/|$)/.test(pathname)) {
    return <Navigate to="/admin" replace />;
  }
  // Area kerja vendor = /vendor/<nama>, bukan /vendor/<angka> (itu profil publik).
  const workspace = /^\/vendor\/[^/]+/.test(pathname)
    && !/^\/vendor\/\d+(?:\/|$)/.test(pathname);
  if (user?.role === 'vendor' && !workspace) {
    return <Navigate to="/vendor/dashboard" replace />;
  }
  return children;
}
