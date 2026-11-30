import { api } from '../../api';

// API laporan admin: transaksi, pencairan, dan pengembalian dana.
const BASE = '/api/admin/reports';
export const payoutStatusLabels = { menunggu: 'Menunggu', diproses: 'Diproses', berhasil: 'Selesai', gagal: 'Gagal', dibatalkan: 'Dibatalkan' };

// Parameter tanggal hanya disertakan bila diisi.
export const listTransactions = ({ start, end } = {}) => api(`${BASE}/transactions?${new URLSearchParams({ ...(start && { start }), ...(end && { end }) })}`);

// status diganti label tampilan ('Selesai' = berhasil) agar cocok dengan dashboard & pencarian admin.
export const listPayouts = async () => (await api(`${BASE}/payouts`)).map(payout => ({ ...payout, status: payoutStatusLabels[payout.status] || payout.status }));

// Daftar refund, dan menandai refund sudah ditransfer.
export const listRefunds = () => api(`${BASE}/refunds`);
export const completeRefund = (id, reference) => api(`${BASE}/refunds/${id}/complete`, { method: 'POST', headers: { 'X-Admin-Payouts': '1' }, body: { reference } });

// Admin memproses pencairan vendor: menunggu -> diproses -> berhasil (wajib referensi transfer) | gagal; menunggu/diproses bisa dibatalkan.
export const decidePayout = async (id, status, reference) => {
  const payout = await api(`${BASE}/payouts/${encodeURIComponent(String(id).replace(/^PCR-/i, ''))}/decision`, { method: 'POST', headers: { 'X-Admin-Payouts': '1' }, body: { status, reference } });
  return { ...payout, status: payoutStatusLabels[payout.status] || payout.status };
};
