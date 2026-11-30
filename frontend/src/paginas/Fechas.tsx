// Listado de fechas (/fechas): todas las fechas agrupadas por semana, de la más reciente a la más vieja,
// con filtros por tienda y por estado (quedan en la URL). No tiene export en Stitch: usa las piezas del resto.

import type { ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useFechas, useTiendas } from '../api/consultas'
import type { EstadoFecha as Estado, Fecha, Tienda } from '../api/tipos'
import { useTitulo } from '../layout/useTitulo'
import { Divisor } from '../ui/Divisor'
import { Cargando, MensajeError, Vacio } from '../ui/Estados'
import { EstadoFecha } from '../ui/EstadoFecha'
import { diaCorto, momentoArgentina } from '../ui/formato'
import { Icono } from '../ui/Icono'
import { LogoTienda } from '../ui/LogoTienda'
import { Selector } from '../ui/Selector'
import { heraldica } from '../ui/tiendas'

const ESTADOS: { valor: Estado; texto: string }[] = [
  { valor: 'EN_CURSO', texto: 'En vivo' },
  { valor: 'TERMINADA', texto: 'Terminadas' },
  { valor: 'PROXIMA', texto: 'Próximas' },
  { valor: 'NO_JUGADA', texto: 'No jugadas' },
]

export function Fechas() {
  useTitulo('Fechas')
  const [params, setParams] = useSearchParams()
  const { data: tiendas = [] } = useTiendas()
  const tienda = tiendas.find((t) => t.id === Number(params.get('tienda')))
  const estado = ESTADOS.find((e) => e.valor === params.get('estado'))?.valor
  const fechas = useFechas({ tienda: tienda?.id, estado })

  const cambiar = (clave: 'tienda' | 'estado', valor: string | undefined) => {
    const nuevos = new URLSearchParams(params)
    if (valor) nuevos.set(clave, valor)
    else nuevos.delete(clave)
    setParams(nuevos, { replace: true, preventScrollReset: true })
  }

  return (
    <div className="contenedor py-space-lg flex flex-col gap-space-lg">
      <div className="flex flex-col gap-2">
        <span className="font-label-sm text-label-sm uppercase tracking-widest text-primary">Calendario del torneo</span>
        <h1 className="font-headline-lg-mobile text-headline-lg-mobile md:font-headline-lg md:text-headline-lg text-on-surface">Fechas</h1>
        <p className="font-body-md text-body-md text-on-surface-variant max-w-2xl">
          Todas las fechas, de la más reciente a la más vieja. Entrá a una para ver su standing y sus mesas.
        </p>
      </div>

      {/* Mobile: dos selectores desplegables lado a lado */}
      <div className="md:hidden grid grid-cols-2 gap-space-xs">
        <Selector etiqueta="Tienda" valor={tienda ? String(tienda.id) : undefined} elegir={(v) => cambiar('tienda', v)}
          opciones={[
            { valor: undefined, texto: 'Todas' },
            ...tiendas.map((t) => ({ valor: String(t.id), texto: t.nombre, icono: <LogoTienda regla={t.regla} className="h-5 w-5" /> })),
          ]} />
        <Selector etiqueta="Estado" valor={estado} elegir={(v) => cambiar('estado', v)}
          opciones={[{ valor: undefined, texto: 'Todas' }, ...ESTADOS.map((e) => ({ valor: e.valor, texto: e.texto }))]} />
      </div>

      {/* Desktop: chips */}
      <div className="hidden md:flex flex-col gap-space-sm">
        <Filtro etiqueta="Tienda">
          <Chip activo={!tienda} onClick={() => cambiar('tienda', undefined)}>Todas</Chip>
          {tiendas.map((t) => (
            <Chip key={t.id} activo={tienda?.id === t.id} claseActiva={heraldica(t.regla).pestanaActiva}
              onClick={() => cambiar('tienda', String(t.id))}>
              <LogoTienda regla={t.regla} className="h-4 w-4" /> {t.nombre}
            </Chip>
          ))}
        </Filtro>
        <Filtro etiqueta="Estado">
          <Chip activo={!estado} onClick={() => cambiar('estado', undefined)}>Todas</Chip>
          {ESTADOS.map((e) => (
            <Chip key={e.valor} activo={estado === e.valor} onClick={() => cambiar('estado', e.valor)}>{e.texto}</Chip>
          ))}
        </Filtro>
      </div>

      {fechas.isPending ? (
        <Cargando texto="Cargando las fechas…" />
      ) : fechas.isError || !fechas.data ? (
        <MensajeError error={fechas.error} reintentar={() => void fechas.refetch()} />
      ) : fechas.data.length === 0 ? (
        <Vacio titulo={tienda || estado ? 'No hay fechas con esos filtros' : 'Todavía no hay fechas cargadas'} />
      ) : (
        <PorSemana fechas={fechas.data} tiendas={tiendas} />
      )}
    </div>
  )
}

function Filtro({ etiqueta, children }: { etiqueta: string; children: ReactNode }) {
  return (
    <div role="group" aria-label={etiqueta} className="flex flex-wrap items-center gap-1">
      <span className="w-16 font-label-sm text-label-sm uppercase tracking-widest text-outline">{etiqueta}</span>
      {children}
    </div>
  )
}

function Chip({ activo, onClick, claseActiva = 'bg-primary-container text-on-primary', children }: {
  activo: boolean
  onClick: () => void
  claseActiva?: string
  children: ReactNode
}) {
  return (
    <button type="button" aria-pressed={activo} onClick={onClick}
      className={`flex items-center gap-1.5 px-3 py-1.5 font-label-sm text-label-sm uppercase tracking-wider transition-colors ${
        activo ? claseActiva : 'bg-surface-container-low text-on-surface-variant hover:bg-surface-container hover:text-on-surface'
      }`}>
      {children}
    </button>
  )
}

function PorSemana({ fechas, tiendas }: { fechas: Fecha[]; tiendas: Tienda[] }) {
  const semanas = [...new Set(fechas.map((f) => f.semana))].sort((a, b) => b - a)
  return (
    <div className="flex flex-col gap-space-xl">
      {semanas.map((s) => (
        <section key={s} aria-label={`Semana ${s}`} className="flex flex-col gap-space-sm">
          <div className="flex items-center gap-space-md">
            <h2 className="font-headline-sm text-headline-sm text-on-surface shrink-0">Semana {s}</h2>
            <Divisor className="flex-1" />
          </div>
          <ul className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-space-sm">
            {fechas.filter((f) => f.semana === s).map((f) => (
              <li key={f.id}><TarjetaFecha fecha={f} tienda={tiendas.find((t) => t.id === f.tiendaId)} /></li>
            ))}
          </ul>
        </section>
      ))}
    </div>
  )
}

function TarjetaFecha({ fecha: f, tienda }: { fecha: Fecha; tienda: Tienda | undefined }) {
  const h = heraldica(tienda?.regla)
  const momento = f.inicio ? momentoArgentina(f.inicio) : null
  const pie =
    f.estado === 'EN_CURSO' ? 'Ver en vivo ›'
      : f.estado === 'TERMINADA' ? 'Ver standing y mesas ›'
        : f.estado === 'PROXIMA' ? 'Ver detalle ›'
          : 'Vale 0 para todos'

  const contenido = (
    <>
      <div className="flex items-center justify-between gap-2">
        <span className="flex items-center gap-2 min-w-0">
          <LogoTienda regla={tienda?.regla} className="h-7 w-7" />
          <span className="font-title-md text-title-md text-on-surface truncate">{f.tienda}</span>
        </span>
        <EstadoFecha estado={f.estado} className="shrink-0" />
      </div>
      <span className="font-body-md text-body-md text-on-surface-variant">
        {momento ? `${momento.dia} ${momento.fecha} · ${momento.hora} hs` : diaCorto(f.dia) || 'Sin día'}
      </span>
      <span className={`flex items-center justify-between font-label-sm text-label-sm uppercase tracking-widest ${
        f.estado === 'EN_CURSO' ? 'text-primary-container' : 'text-outline'
      }`}>
        {pie}
        {f.provisoria && f.estado === 'EN_CURSO' && <Icono nombre="local_fire_department" relleno className="text-[16px] animate-pulse" />}
      </span>
    </>
  )
  const clase = `flex flex-col gap-space-sm p-space-md bg-surface-container-low border-l-[3px] ${
    f.estado === 'EN_CURSO' ? 'border-primary-container shadow-brasa' : f.estado === 'NO_JUGADA' ? 'border-surface-container-highest opacity-70' : h.borde
  }`

  return f.estado === 'NO_JUGADA' ? (
    <div className={clase}>{contenido}</div>
  ) : (
    <Link to={`/fechas/${f.id}`} className={`${clase} hover:bg-surface-container transition-colors`}>{contenido}</Link>
  )
}
