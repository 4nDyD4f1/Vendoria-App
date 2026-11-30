import { api } from '../../api';

// API klaim vendor beserta pilihan filter status.
const BASE = '/api/vendor/claims';
export const claimFilters = [['semua', 'Semua'], ['diajukan', 'Diajukan'], ['ditinjau', 'Ditinjau'], ['disetujui', 'Disetujui'], ['ditolak', 'Ditolak'], ['selesai', 'Selesai']];
export const claimLabels = Object.fromEntries(claimFilters.slice(1));

export const listVendorClaims = () => api(BASE);

// URL satu klaim tanpa awalan "KLM-".
const claimPath = id => `${BASE}/${encodeURIComponent(String(id).replace(/^KLM-/i, ''))}`;
// Kirim tanggapan atas laporan customer, boleh disertai foto.
export const respondVendorClaim = (id, text, photo) => {
  const body = new FormData();
  body.append('data', new Blob([JSON.stringify({ text })], { type: 'application/json' }));
  if (photo) body.append('photo', photo);
  return api(`${claimPath(id)}/response`, { method: 'POST', headers: { 'X-Vendor-Claims': '1' }, body });
};
export const confirmVendorReturn = id => api(`${claimPath(id)}/returned`, { method: 'POST', headers: { 'X-Vendor-Claims': '1' } });

// from = status yang dilihat vendor; server menolak (409) bila sudah berubah.
export const processVendorClaim = (id, from) =>
  api(`${BASE}/${encodeURIComponent(String(id).replace(/^KLM-/i, ''))}/process`, { method: 'POST', headers: { 'X-Vendor-Claims': '1' }, body: { from } });
