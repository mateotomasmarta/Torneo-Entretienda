import type { Regla } from '../api/tipos'
import { heraldica } from './tiendas'

/** Chip de tienda: punto de color + nombre en mayúsculas (como en el header y las tablas de Stitch). */
export function ChipTienda({ nombre, regla, className = '' }: { nombre: string; regla: Regla | null | undefined; className?: string }) {
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 bg-surface-container-low ${className}`}>
      <span className={`w-1.5 h-1.5 rounded-full ${heraldica(regla).punto}`} />
      <span className="font-label-sm text-label-sm uppercase text-on-surface">{nombre}</span>
    </span>
  )
}
