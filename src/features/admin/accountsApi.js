import { api } from '../../api';

// Daftar akun customer dan vendor untuk admin.
export const listAccounts = () => api('/api/admin/accounts');
