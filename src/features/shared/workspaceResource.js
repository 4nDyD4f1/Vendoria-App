import { createContext, useContext } from 'react';
import { resources } from '../vendor/vendorData';

// Context agar halaman daftar yang sama bisa dipakai area vendor maupun admin.
export const WorkspaceResourceContext = createContext({ resources, rootPath: '/vendor' });

// Mengambil konfigurasi satu resource beserta path dasarnya.
export function useWorkspaceResource(key) {
  const config = useContext(WorkspaceResourceContext);
  const resource = config.resources[key];
  return { resource, base: `${config.rootPath}/${resource.path}`, renderActions: config.renderActions };
}
