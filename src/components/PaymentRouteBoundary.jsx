import { useEffect } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../AuthContext';
import { authDestination } from '../authDestination';
import { canEnterPayment, clearPaymentEntry, paymentOrders } from '../features/interface/paymentEntry';
import Skeleton from './Skeleton';

// Penjaga rute /pembayaran: hanya customer yang masuk lewat alur checkout yang sah.
export default function PaymentRouteBoundary({ children }) {
  const { user, loading } = useAuth();
  const location = useLocation();
  const payment = /^\/pembayaran(?:\/|$)/i.test(location.pathname);
  // Meninggalkan area pembayaran menghapus tanda izin masuk.
  useEffect(() => { if (!payment) clearPaymentEntry(); }, [payment, location.key]);

  if (!payment) return children;
  if (loading) return <Skeleton variant="page" label="Memuat akun..." />;
  if (!user) return <Navigate to="/login" replace />;
  if (user.role !== 'customer') return <Navigate to={authDestination(user.role)} replace />;
  const orders = paymentOrders(new URLSearchParams(location.search).get('orders'));
  // Dibuka langsung lewat URL tanpa izin -> kembali ke keranjang.
  if (!canEnterPayment(user.user_id, location.state, orders)) {
    return <Navigate to={`/keranjang${orders ? `?orders=${orders}` : ''}`} replace />;
  }
  return children;
}
