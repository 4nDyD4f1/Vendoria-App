// Stored numbers may be 08…, +62…, 62… or 8…; wa.me needs the country code and digits only.
// Ubah nomor telepon menjadi tautan wa.me.
export function whatsappUrl(phone) {
  const text = String(phone).trim();
  let digits = text.replace(/\D/g, '');
  const foreign = text.startsWith('+') && !digits.startsWith('62');
  if (!foreign) digits = `62${digits.replace(/^(62)?0*/, '')}`;
  return `https://wa.me/${digits}`;
}
