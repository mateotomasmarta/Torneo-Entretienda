import type { Regla } from '../api/tipos'
import { heraldica } from './tiendas'

/** Logo de la tienda; si no tiene, el punto de su color. Decorativo: el nombre va siempre al lado. */
export function LogoTienda({ regla, className = 'h-6 w-6' }: { regla: Regla | null | undefined; className?: string }) {
  const h = heraldica(regla)
  if (!h.logo) return <span aria-hidden="true" className={`rounded-full ${h.punto} ${className}`} />
  return <img src={h.logo} alt="" className={`object-contain shrink-0 ${className}`} loading="lazy" />
}
