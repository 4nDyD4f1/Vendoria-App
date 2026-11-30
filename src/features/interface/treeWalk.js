// Tanpa impor gaya Figma: dipakai header di halaman login, jadi harus tetap ringan.
// Gabungan seluruh teks di dalam node.
export function nodeText(node) {
  if (typeof node === 'string' || typeof node === 'number') return String(node);
  return (node?.children || []).map(nodeText).filter(Boolean).join(' ');
}
// Semua node (termasuk dirinya) yang memenuhi syarat.
export function descendants(node, predicate) {
  if (!node || typeof node !== 'object') return [];
  return [...(predicate(node) ? [node] : []), ...(node.children || []).flatMap(child => descendants(child, predicate))];
}
