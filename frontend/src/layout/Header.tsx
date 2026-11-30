// Header público. Desktop: design/stitch/inicio_tabla_general (logo, chips de tiendas, buscador, nav).
// Mobile: design/stitch/inicio_tabla_general_mobile (título compacto + lupa).

import { useState, type FormEvent } from 'react'
import { Link, NavLink, useLocation, useNavigate } from 'react-router'
import { useFechasEnCurso, useTiendas } from '../api/consultas'
import { Icono } from '../ui/Icono'
import { heraldica } from '../ui/tiendas'
import { SECCIONES, TEMPORADA } from './navegacion'

export function Header() {
  return (
    <header className="fixed top-0 left-0 w-full z-50 pt-safe bg-surface-container-lowest/90 backdrop-blur-md shadow-[0_1px_8px_rgba(0,0,0,0.6)]">
      <HeaderMobile />
      <HeaderDesktop />
    </header>
  )
}

function Marca({ compacta = false }: { compacta?: boolean }) {
  return (
    <Link to="/" className="flex items-center gap-space-sm min-w-max" aria-label="Torneo Entretienda Lairen, inicio">
      <img src="/favicon.svg" alt="" className={compacta ? 'h-7 w-7' : 'h-8 w-8'} />
      <span className="flex flex-col">
        <span className="font-headline-sm text-headline-sm text-primary tracking-wide leading-none">
          {compacta ? 'Torneo Lairen' : 'Torneo Entretienda Lairen'}
        </span>
        <span className="font-label-sm text-label-sm uppercase tracking-widest text-outline mt-1">
          {TEMPORADA} • Entretienda
        </span>
      </span>
    </Link>
  )
}

function HeaderMobile() {
  return (
    <div className="md:hidden h-16 px-margin flex items-center justify-between">
      <Marca compacta />
      <Link
        to="/buscar"
        aria-label="Buscar jugador"
        className="w-11 h-11 flex items-center justify-center text-on-surface-variant hover:text-on-surface transition-colors"
      >
        <Icono nombre="search" className="text-[22px]" />
      </Link>
    </div>
  )
}

function HeaderDesktop() {
  return (
    <div className="hidden md:flex h-20 contenedor items-center justify-between gap-space-md">
      <Marca />
      <ChipsTiendas />
      <BuscadorHeader />
      <nav aria-label="Principal" className="hidden lg:flex items-center gap-space-lg">
        {SECCIONES.map((s) => (
          <NavLink
            key={s.ruta}
            to={s.ruta}
            end={s.ruta === '/'}
            className={({ isActive }) =>
              `font-label-md text-label-md uppercase tracking-wider flex items-center gap-1.5 transition-colors ${
                isActive ? 'text-primary font-bold' : 'text-on-surface-variant hover:text-on-surface'
              }`
            }
          >
            {s.enVivo && <PuntoEnVivo />}
            {s.etiqueta}
          </NavLink>
        ))}
      </nav>
    </div>
  )
}

/** Chips de las tres tiendas, como accesos a sus tablas (solo en pantallas anchas). */
function ChipsTiendas() {
  const { data: tiendas } = useTiendas()
  if (!tiendas) return null
  return (
    <div className="hidden xl:flex items-center gap-space-xs">
      {tiendas.map((t) => (
        <Link
          key={t.id}
          to={`/tiendas/${t.id}`}
          className="flex items-center gap-1.5 px-2.5 py-1 bg-surface-container-low hover:bg-surface-container transition-colors"
        >
          <span className={`w-1.5 h-1.5 rounded-full ${heraldica(t.regla).punto}`} />
          <span className="font-label-sm text-label-sm uppercase text-on-surface">{t.nombre}</span>
        </Link>
      ))}
    </div>
  )
}

function BuscadorHeader() {
  const navegar = useNavigate()
  const { pathname } = useLocation()
  const [texto, setTexto] = useState('')

  if (pathname === '/buscar') return <div className="flex-1" /> // la pantalla ya tiene su buscador

  const enviar = (e: FormEvent) => {
    e.preventDefault()
    navegar(`/buscar${texto.trim() ? `?q=${encodeURIComponent(texto.trim())}` : ''}`)
    setTexto('')
  }

  return (
    <form role="search" onSubmit={enviar} className="flex-1 max-w-md mx-space-sm">
      <label className="relative flex items-center w-full">
        <span className="sr-only">Buscar jugador</span>
        <Icono nombre="search" className="absolute left-3 text-outline text-[18px] pointer-events-none" />
        <input
          type="search"
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          placeholder="Buscar jugador..."
          className="w-full bg-surface-container-lowest text-on-surface placeholder:text-outline font-body-sm text-body-sm pl-9 pr-3 py-2 border border-transparent outline-none focus:bg-surface-container focus:border-secondary transition-colors"
        />
      </label>
    </form>
  )
}

/** Punto naranja de "en vivo": late solo si hay una fecha en curso. */
export function PuntoEnVivo({ className = 'w-2 h-2' }: { className?: string }) {
  const { data } = useFechasEnCurso()
  const hayEnVivo = (data?.length ?? 0) > 0
  return (
    <span
      aria-hidden="true"
      className={`${className} rounded-full ${hayEnVivo ? 'bg-primary-container animate-pulse' : 'bg-outline-variant'}`}
    />
  )
}
