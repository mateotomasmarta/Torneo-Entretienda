// Podio de los 3 primeros: design/stitch/inicio_tabla_general (Top 3 Podium Cards) y la versión mobile
// (Cresta de Campeones). En lugar del mazo y el récord (el back no los tiene) se muestran las fechas jugadas.

import { Link } from 'react-router'
import type { FilaTabla } from '../api/tipos'
import { nombreCorto, porcentaje } from '../ui/formato'
import { Icono } from '../ui/Icono'

const MEDALLA = {
  1: { nombre: 'Oro', franja: 'bg-secondary-fixed-dim shadow-[0_0_12px_rgba(249,189,34,0.6)]', texto: 'text-secondary' },
  2: { nombre: 'Plata', franja: 'bg-plata', texto: 'text-on-surface' },
  3: { nombre: 'Bronce', franja: 'bg-bronce', texto: 'text-primary' },
} as const

function medalla(posicion: number) {
  return MEDALLA[Math.min(Math.max(posicion, 1), 3) as 1 | 2 | 3]
}

export function Podio({ filas, provisoria }: { filas: FilaTabla[]; provisoria: boolean }) {
  const top = filas.slice(0, 3)
  if (top.length === 0) return null
  const [primero, ...resto] = top

  return (
    <>
      {/* Desktop: 2 · 1 · 3 */}
      <div className="hidden md:grid grid-cols-3 gap-space-md mb-8">
        {top.map((fila, i) => (
          <TarjetaDesktop key={fila.jugador.id} fila={fila} destacada={i === 0} provisoria={provisoria}
            orden={i === 0 ? 'order-2' : i === 1 ? 'order-1' : 'order-3'} />
        ))}
      </div>

      {/* Mobile: el primero grande y los otros dos al lado */}
      <div className="md:hidden flex flex-col gap-space-xs mb-space-md">
        <div className="flex items-center justify-between px-1">
          <span className="font-headline-sm text-headline-sm text-on-surface">Podio</span>
          <span className="font-label-sm text-label-sm text-outline uppercase tracking-widest">Top 3</span>
        </div>
        <Link to={`/jugadores/${primero.jugador.id}`} className="relative overflow-hidden bg-surface-container-high p-space-sm shadow-md">
          <div className="absolute -right-8 -bottom-8 w-28 h-28 rounded-full bg-secondary/15 blur-2xl pointer-events-none" />
          <div className="relative z-10 flex items-center justify-between gap-space-sm">
            <div className="flex items-center gap-space-sm min-w-0">
              <div className="relative shrink-0 w-12 h-12 bg-surface-container-lowest flex items-center justify-center shadow-inner">
                <span className="font-headline-sm text-headline-sm text-secondary font-bold">{primero.posicion}</span>
                <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-secondary flex items-center justify-center">
                  <Icono nombre="military_tech" relleno className="text-on-secondary text-[10px]" />
                </span>
              </div>
              <div className="flex flex-col min-w-0">
                <span className="font-title-md text-title-md text-on-surface truncate">{nombreCorto(primero.jugador.nombre)}</span>
                <span className="font-body-sm text-body-sm text-outline">OMW {porcentaje(primero.promedioOponente)}</span>
              </div>
            </div>
            <div className="flex flex-col items-end shrink-0 pl-2">
              <span className="font-display-hero-mobile text-display-hero-mobile text-secondary font-bold leading-none datos">{primero.total}</span>
              <span className="font-label-sm text-label-sm text-outline uppercase tracking-widest">Puntos</span>
            </div>
          </div>
        </Link>
        {resto.length > 0 && (
          <div className="grid grid-cols-2 gap-space-xs">
            {resto.map((fila) => (
              <Link key={fila.jugador.id} to={`/jugadores/${fila.jugador.id}`} className="bg-surface-container p-space-sm flex flex-col justify-between gap-space-xs shadow-sm">
                <span className="w-6 h-6 bg-surface-container-lowest text-on-surface-variant font-label-sm text-label-sm flex items-center justify-center">
                  {fila.posicion}
                </span>
                <div>
                  <span className="font-body-md text-body-md text-on-surface font-semibold block truncate">{nombreCorto(fila.jugador.nombre)}</span>
                  <span className="font-body-sm text-body-sm text-outline block">OMW {porcentaje(fila.promedioOponente)}</span>
                </div>
                <div className="flex items-baseline justify-between pt-1">
                  <span className="font-label-sm text-label-sm text-outline uppercase tracking-wider">Pts</span>
                  <span className={`font-headline-sm text-headline-sm font-bold datos ${medalla(fila.posicion).texto}`}>{fila.total}</span>
                </div>
              </Link>
            ))}
          </div>
        )}
      </div>
    </>
  )
}

function TarjetaDesktop({ fila, destacada, provisoria, orden }: {
  fila: FilaTabla
  destacada: boolean
  provisoria: boolean
  orden: string
}) {
  const m = medalla(fila.posicion)
  return (
    <Link
      to={`/jugadores/${fila.jugador.id}`}
      className={`${orden} group p-space-md flex flex-col justify-between relative overflow-hidden transition-colors ${
        destacada
          ? 'bg-gradient-to-b from-surface-container to-surface-container-low hover:bg-surface-container-high shadow-xl'
          : 'bg-surface-container-low hover:bg-surface-container shadow-md'
      }`}
    >
      <div className={`absolute top-0 left-0 w-full ${destacada ? 'h-1.5' : 'h-1'} ${m.franja}`} />
      {destacada && <div className="absolute -right-10 -bottom-10 w-36 h-36 bg-secondary/10 rounded-full blur-2xl pointer-events-none" />}
      <div>
        <div className="flex items-start justify-between">
          <div className={`${destacada ? 'w-14 h-16 shadow-[0_0_15px_rgba(249,189,34,0.25)]' : 'w-12 h-14'} bg-surface-container-highest flex flex-col items-center justify-center`}>
            {destacada && <Icono nombre="crown" className="text-secondary text-[16px] -mb-1" />}
            <span className={`font-headline-md text-headline-md leading-none ${m.texto} ${destacada ? 'font-bold' : ''}`}>{fila.posicion}</span>
            <span className={`font-label-sm text-label-sm uppercase ${destacada ? 'text-secondary' : 'text-outline-variant'}`}>{m.nombre}</span>
          </div>
          {destacada && (
            <span className="font-label-sm text-label-sm text-primary uppercase tracking-widest">
              {provisoria ? 'Líder provisorio' : 'Líder'}
            </span>
          )}
        </div>
        <h3 className={`mt-4 text-on-surface tracking-wide group-hover:text-primary transition-colors ${
          destacada ? 'font-headline-md text-headline-md font-bold' : 'font-headline-sm text-headline-sm font-semibold'
        }`}>
          {fila.jugador.nombre}
        </h3>
      </div>
      <div className="mt-6 bg-surface-container-lowest p-3 flex items-center justify-between datos">
        <div>
          <span className={`font-label-sm text-label-sm uppercase block ${destacada ? 'text-secondary' : 'text-outline'}`}>Puntos</span>
          <span className={destacada
            ? 'font-display-hero-mobile text-display-hero-mobile text-secondary font-bold leading-none'
            : 'font-headline-md text-headline-md text-on-surface'}>
            {fila.total}
          </span>
        </div>
        <div className="text-center">
          <span className="font-label-sm text-label-sm uppercase text-outline block">OMW%</span>
          <span className="font-title-md text-title-md text-secondary-fixed-dim">{porcentaje(fila.promedioOponente)}</span>
        </div>
        <div className="text-right">
          <span className="font-label-sm text-label-sm uppercase text-outline block">Fechas</span>
          <span className="font-title-md text-title-md text-on-surface">{fila.fechasJugadas}</span>
        </div>
      </div>
    </Link>
  )
}
