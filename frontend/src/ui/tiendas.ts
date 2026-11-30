// Heráldica de cada tienda (design/DESIGN.md → Store Heraldry Tokens). Se elige por la regla,
// que es fija, y no por el nombre ni el id.

import type { Regla } from '../api/tipos'

export interface Heraldica {
  /** Clases de Tailwind ya escritas completas, para que Tailwind las detecte. */
  punto: string
  borde: string
  texto: string
  bordeIzquierdo: string
  barra: string
}

const HERALDICA: Record<Regla, Heraldica> = {
  DEALERS: {
    punto: 'bg-dealers',
    borde: 'border-dealers',
    texto: 'text-dealers-claro',
    bordeIzquierdo: 'hover:border-l-dealers',
    barra: 'bg-dealers',
  },
  ANTIGUA: {
    punto: 'bg-antigua',
    borde: 'border-antigua',
    texto: 'text-antigua-claro',
    bordeIzquierdo: 'hover:border-l-antigua',
    barra: 'bg-antigua',
  },
  CITADEL: {
    punto: 'bg-citadel',
    borde: 'border-citadel',
    texto: 'text-citadel-claro',
    bordeIzquierdo: 'hover:border-l-citadel',
    barra: 'bg-citadel',
  },
}

const NEUTRA: Heraldica = {
  punto: 'bg-outline',
  borde: 'border-outline-variant',
  texto: 'text-on-surface-variant',
  bordeIzquierdo: 'hover:border-l-outline',
  barra: 'bg-outline',
}

export function heraldica(regla: Regla | null | undefined): Heraldica {
  return regla ? HERALDICA[regla] : NEUTRA
}
