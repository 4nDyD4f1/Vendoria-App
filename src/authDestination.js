// Halaman tujuan setelah login sesuai peran.
export const authDestination = role => role === 'admin' ? '/admin' : role === 'vendor' ? '/vendor/dashboard' : '/';
