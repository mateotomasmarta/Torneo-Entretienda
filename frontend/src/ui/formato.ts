// Formatos para mostrar datos (siempre en español de Argentina).

/** 0.684 → "68.4%"; null → "—". El back manda el dato de oponente entre 0 y 1. */
export function porcentaje(valor: number | null | undefined): string {
  if (valor === null || valor === undefined) return '—'
  return `${(valor * 100).toFixed(1)}%`
}

/** "Rodrigo Alarcón" → "Rodrigo A." (para tarjetas angostas en mobile). */
export function nombreCorto(nombre: string): string {
  const partes = nombre.trim().split(/\s+/)
  if (partes.length < 2) return nombre
  return `${partes[0]} ${partes[partes.length - 1][0]}.`
}

/** Inicial para el avatar del jugador. */
export function inicial(nombre: string): string {
  return nombre.trim().charAt(0).toUpperCase() || '?'
}

/** Hace cuánto pasó algo: "recién", "hace 4 min", "hace 2 h". */
export function haceCuanto(momento: number, ahora = Date.now()): string {
  const minutos = Math.floor((ahora - momento) / 60_000)
  if (minutos < 1) return 'recién'
  if (minutos < 60) return `hace ${minutos} min`
  const horas = Math.floor(minutos / 60)
  if (horas < 24) return `hace ${horas} h`
  return `hace ${Math.floor(horas / 24)} d`
}

/** "2026-11-24" → "lun 24/11". */
export function diaCorto(dia: string | null): string {
  if (!dia) return ''
  const [a, m, d] = dia.split('-').map(Number)
  const fecha = new Date(a, m - 1, d)
  const semana = fecha.toLocaleDateString('es-AR', { weekday: 'short' }).replace('.', '')
  return `${semana} ${String(d).padStart(2, '0')}/${String(m).padStart(2, '0')}`
}
