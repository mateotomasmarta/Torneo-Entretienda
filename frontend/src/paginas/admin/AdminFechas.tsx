// Admin → Fechas: alta por link o TID de TopDeck, y la lista con sincronizar y borrar.
// design/stitch/panel_de_administraci_n ("Cargar nueva fecha oficial" y "Fechas registradas").
// Sin el "Registro de TopDeck" con hashes de Stitch: el back no guarda esa auditoría.

import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { useAltaFecha, useBorrarFecha, useFechas, useSincronizarFecha, useTiendas } from '../../api/consultas'
import type { Fecha } from '../../api/tipos'
import { useTitulo } from '../../layout/useTitulo'
import { Cargando, MensajeError, Vacio } from '../../ui/Estados'
import { EstadoFecha } from '../../ui/EstadoFecha'
import { diaCorto, haceCuanto } from '../../ui/formato'
import { Icono } from '../../ui/Icono'
import { LogoTienda } from '../../ui/LogoTienda'
import { heraldica } from '../../ui/tiendas'
import { claseCampo } from './estilos'
import { AvisoResultado, BotonPrincipal, CabeceraAdmin, Campo, Confirmar, Tarjeta, type Resultado } from './piezas'

export function AdminFechas() {
  useTitulo('Admin · Fechas')
  const [resultado, setResultado] = useState<Resultado>(null)

  return (
    <div className="flex flex-col gap-space-lg max-w-6xl">
      <CabeceraAdmin titulo="Fechas"
        descripcion="Cargá cada fecha pegando el link de TopDeck. Si ya empezó o terminó, se sincroniza en el momento; las que están en curso se actualizan solas cada minuto." />
      <AltaFecha avisar={setResultado} />
      <AvisoResultado resultado={resultado} cerrar={() => setResultado(null)} />
      <ListaFechas avisar={setResultado} />
    </div>
  )
}

function AltaFecha({ avisar }: { avisar: (r: Resultado) => void }) {
  const { data: tiendas = [] } = useTiendas()
  const { data: fechas = [] } = useFechas()
  const alta = useAltaFecha()
  const ultimaSemana = fechas.length ? Math.max(...fechas.map((f) => f.semana)) : 1
  const [link, setLink] = useState('')
  const [tiendaId, setTiendaId] = useState('')
  const [semana, setSemana] = useState('')

  const enviar = (e: FormEvent) => {
    e.preventDefault()
    avisar(null)
    alta.mutate(
      { link: link.trim(), tiendaId: Number(tiendaId), semana: Number(semana || ultimaSemana) },
      {
        onSuccess: (f) => {
          avisar({
            tipo: 'ok',
            texto: <>Fecha cargada: <strong>{f.tienda}, semana {f.semana}</strong> ({f.estado.toLowerCase().replace('_', ' ')}).{' '}
              <Link to={`/fechas/${f.id}`} className="text-primary hover:underline">Ver fecha ›</Link></>,
          })
          setLink('')
        },
        onError: (error) => avisar({ tipo: 'error', error }),
      },
    )
  }

  return (
    <Tarjeta titulo="Cargar fecha" icono="upload" subtitulo="Desde TopDeck.gg">
      <form onSubmit={enviar} className="flex flex-col gap-space-md">
        <Campo etiqueta="Link o TID del torneo" ayuda="Por ejemplo https://topdeck.gg/event/mini-liga-fecha-1 o solo mini-liga-fecha-1">
          <span className="relative flex items-center">
            <Icono nombre="link" className="absolute left-3 text-outline text-[18px] pointer-events-none" />
            <input value={link} onChange={(e) => setLink(e.target.value)} required placeholder="https://topdeck.gg/event/…"
              className={claseCampo('pl-9')} />
          </span>
        </Campo>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-space-md">
          <Campo etiqueta="Tienda">
            <select value={tiendaId} onChange={(e) => setTiendaId(e.target.value)} required className={claseCampo()}>
              <option value="" disabled>Elegí la tienda…</option>
              {tiendas.map((t) => <option key={t.id} value={t.id}>{t.nombre}</option>)}
            </select>
          </Campo>
          <Campo etiqueta="Semana" ayuda="Si es una fecha atrasada, poné la semana original. Si la semana no existe, se crea sola.">
            <input type="number" min={1} value={semana} onChange={(e) => setSemana(e.target.value)} placeholder={String(ultimaSemana)}
              className={claseCampo()} />
          </Campo>
        </div>
        <BotonPrincipal type="submit" icono="sync" ocupado={alta.isPending} disabled={!link.trim() || !tiendaId}>
          {alta.isPending ? 'Consultando TopDeck…' : 'Validar y cargar fecha'}
        </BotonPrincipal>
      </form>
    </Tarjeta>
  )
}

function ListaFechas({ avisar }: { avisar: (r: Resultado) => void }) {
  const { data: tiendas = [] } = useTiendas()
  const [tienda, setTienda] = useState<number | null>(null)
  const fechas = useFechas(tienda ? { tienda } : {})
  const sincronizar = useSincronizarFecha()
  const borrar = useBorrarFecha()
  const [aBorrar, setABorrar] = useState<Fecha | null>(null)

  const sync = (f: Fecha) => {
    avisar(null)
    sincronizar.mutate(f.id, {
      onSuccess: () => avisar({ tipo: 'ok', texto: <>Sincronizada: <strong>{f.tienda}, semana {f.semana}</strong>.</> }),
      onError: (error) => avisar({ tipo: 'error', error }),
    })
  }
  const confirmarBorrado = () => {
    const f = aBorrar!
    borrar.mutate(f.id, {
      onSuccess: () => {
        setABorrar(null)
        avisar({ tipo: 'ok', texto: <>Borrada la fecha de <strong>{f.tienda}, semana {f.semana}</strong>.</> })
      },
      onError: (error) => {
        setABorrar(null)
        avisar({ tipo: 'error', error })
      },
    })
  }

  const filtro = (
    <div role="group" aria-label="Filtrar por tienda" className="flex flex-wrap gap-1">
      {[{ id: null, nombre: 'Todas', regla: null }, ...tiendas].map((t) => (
        <button key={t.id ?? 'todas'} type="button" aria-pressed={tienda === t.id} onClick={() => setTienda(t.id)}
          className={`px-3 py-1 font-label-sm text-label-sm uppercase tracking-widest transition-colors ${
            tienda === t.id ? (t.regla ? heraldica(t.regla).pestanaActiva : 'bg-surface-container-high text-secondary') : 'bg-surface-container text-on-surface-variant hover:text-on-surface'
          }`}>
          {t.nombre}
        </button>
      ))}
    </div>
  )

  return (
    <Tarjeta titulo="Fechas cargadas" icono="event_available" subtitulo="De la más reciente a la más vieja" acciones={filtro}>
      {fechas.isPending ? (
        <Cargando />
      ) : fechas.isError ? (
        <MensajeError error={fechas.error} reintentar={() => void fechas.refetch()} />
      ) : !fechas.data?.length ? (
        <Vacio titulo="Todavía no hay fechas">Cargá la primera con el formulario de arriba.</Vacio>
      ) : (
        <ul className="flex flex-col divide-y divide-surface-container">
          {fechas.data.map((f) => {
            const t = tiendas.find((x) => x.id === f.tiendaId)
            const sincronizando = sincronizar.isPending && sincronizar.variables === f.id
            return (
              <li key={f.id} className="grid grid-cols-[1fr_auto] md:grid-cols-[14rem_6rem_9rem_8rem_1fr_auto] items-center gap-x-space-md gap-y-1 py-3">
                <span className="flex items-center gap-2 min-w-0">
                  <LogoTienda regla={t?.regla} className="h-6 w-6" />
                  <span className="font-title-md text-title-md text-on-surface truncate">{f.tienda}</span>
                </span>
                <span className="md:order-last flex items-center gap-1 justify-self-end">
                  {f.estado !== 'NO_JUGADA' && (
                    <Link to={`/fechas/${f.id}`} aria-label={`Ver fecha ${f.tienda} semana ${f.semana}`} title="Ver"
                      className="w-9 h-9 flex items-center justify-center bg-surface-container hover:bg-surface-container-high text-on-surface-variant">
                      <Icono nombre="visibility" className="text-[18px]" />
                    </Link>
                  )}
                  <button type="button" onClick={() => sync(f)} disabled={f.estado === 'NO_JUGADA' || sincronizando}
                    aria-label={`Sincronizar ${f.tienda} semana ${f.semana}`} title="Sincronizar con TopDeck"
                    className="w-9 h-9 flex items-center justify-center bg-surface-container hover:bg-surface-container-high text-secondary disabled:opacity-30 disabled:pointer-events-none">
                    <Icono nombre="sync" className={`text-[18px] ${sincronizando ? 'animate-spin' : ''}`} />
                  </button>
                  <button type="button" onClick={() => setABorrar(f)}
                    aria-label={`Borrar ${f.tienda} semana ${f.semana}`} title="Borrar"
                    className="w-9 h-9 flex items-center justify-center bg-surface-container hover:bg-error-container/50 text-error">
                    <Icono nombre="delete" className="text-[18px]" />
                  </button>
                </span>
                <span className="font-body-md text-body-md text-on-surface-variant">Semana {f.semana}</span>
                <span className="font-body-md text-body-md text-on-surface-variant">{diaCorto(f.dia) || '—'}</span>
                <EstadoFecha estado={f.estado} />
                <span className="col-span-2 md:col-span-1 font-body-sm text-body-sm text-outline truncate">
                  {f.tid ?? 'Sin torneo'}{f.ultimaSincronizacion ? ` · sincronizada ${haceCuanto(Date.parse(f.ultimaSincronizacion))}` : ''}
                </span>
              </li>
            )
          })}
        </ul>
      )}

      {aBorrar && (
        <Confirmar titulo="¿Borrar esta fecha?" textoConfirmar="Borrar fecha" peligro ocupado={borrar.isPending}
          confirmar={confirmarBorrado} cancelar={() => setABorrar(null)}>
          <p>Se borra la fecha de <strong className="text-on-surface">{aBorrar.tienda}, semana {aBorrar.semana}</strong> con todos sus resultados y partidos. Las tablas se recalculan solas.</p>
          <p>Los jugadores que solo jugaron esa fecha también se borran. No se puede deshacer, pero la fecha se puede volver a cargar con su link.</p>
        </Confirmar>
      )}
    </Tarjeta>
  )
}
