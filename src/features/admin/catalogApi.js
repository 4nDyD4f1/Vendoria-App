import { api } from '../../api';

// API katalog admin; status server (huruf kecil) diubah menjadi label.
const BASE = '/api/admin/catalog';
const labels = { aktif: 'Aktif', nonaktif: 'Nonaktif', arsip: 'Arsip' };
const toRecord = item => ({ ...item, status: labels[item.status] || item.status });

export const listCatalog = async () => (await api(BASE)).map(toRecord);

// Ubah status alat; header khusus diwajibkan server sebagai penangkal CSRF.
export const saveCatalogStatus = async (id, status) =>
  toRecord(await api(`${BASE}/${encodeURIComponent(id)}/status`, { method: 'PUT', headers: { 'X-Admin-Catalog': '1' }, body: { status: status.toLowerCase() } }));
