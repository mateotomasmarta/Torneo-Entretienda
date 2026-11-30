import type { EstadoFecha as Estado } from '../api/tipos'

const ESTADOS: Record<Estado, { texto: string; clase: string }> = {
  EN_CURSO: { texto: 'En vivo', clase: 'text-primary-container' },
  TERMINADA: { texto: 'Terminada', clase: 'text-on-surface-variant' },
  PROXIMA: { texto: 'Próxima', clase: 'text-secondary' },
  NO_JUGADA: { texto: 'No se jugó', clase: 'text-outline' },
}

/** Estado de una fecha en mayúsculas; "En vivo" con el punto que late. */
export function EstadoFecha({ estado, className = '' }: { estado: Estado; className?: string }) {
  const e = ESTADOS[estado]
  return (
    <span className={`flex items-center gap-1.5 font-label-sm text-label-sm uppercase tracking-widest ${e.clase} ${className}`}>
      {estado === 'EN_CURSO' && <span className="w-1.5 h-1.5 rounded-full bg-primary-container animate-pulse" />}
      {e.texto}
    </span>
  )
}
