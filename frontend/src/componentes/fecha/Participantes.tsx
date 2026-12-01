// Botón "Participantes" de una fecha próxima, con la cantidad de inscriptos en TopDeck, y el popup con la lista.

import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { useInscriptos } from '../../api/consultas'
import { Cargando, MensajeError } from '../../ui/Estados'
import { haceCuanto, inicial } from '../../ui/formato'
import { Icono } from '../../ui/Icono'

export function Participantes({ fechaId }: { fechaId: number }) {
  const consulta = useInscriptos(fechaId)
  const [abierto, setAbierto] = useState(false)
  const cantidad = consulta.data?.cantidad

  return (
    <>
      <button type="button" onClick={() => setAbierto(true)}
        aria-label={cantidad === undefined ? 'Participantes' : `Participantes: ${cantidad}`}
        className="flex items-center justify-center gap-2 px-5 py-2.5 bg-surface-container-lowest hover:bg-surface-container text-on-surface font-label-md text-label-md uppercase tracking-wider border border-outline-variant transition-colors">
        <Icono nombre="group" className="text-[18px] text-secondary" /> Participantes
        <span className="min-w-6 px-1.5 py-0.5 bg-secondary-container text-on-secondary-container text-center">
          {consulta.isPending ? '…' : consulta.isError ? '?' : cantidad}
        </span>
      </button>
      {abierto && <Popup consulta={consulta} cerrar={() => setAbierto(false)} />}
    </>
  )
}

function Popup({ consulta, cerrar }: { consulta: ReturnType<typeof useInscriptos>; cerrar: () => void }) {
  const boton = useRef<HTMLButtonElement>(null)
  useEffect(() => {
    boton.current?.focus()
    const tecla = (e: KeyboardEvent) => e.key === 'Escape' && cerrar()
    document.addEventListener('keydown', tecla)
    return () => document.removeEventListener('keydown', tecla)
  }, [cerrar])

  const datos = consulta.data
  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 px-margin" onMouseDown={cerrar}>
      <div role="dialog" aria-modal="true" aria-label="Inscriptos" onMouseDown={(e) => e.stopPropagation()}
        className="w-full max-w-md max-h-[80vh] bg-[#181820] border border-[#3f3f46] shadow-[0_8px_24px_rgba(0,0,0,0.6)] flex flex-col">
        <header className="flex items-center justify-between gap-space-sm p-space-md border-b border-[#3f3f46]">
          <h2 className="flex items-center gap-2 font-headline-sm text-headline-sm text-on-surface">
            <Icono nombre="group" className="text-secondary" />
            Inscriptos{datos && <span className="text-outline">({datos.cantidad})</span>}
          </h2>
          <button ref={boton} type="button" onClick={cerrar} aria-label="Cerrar"
            className="p-1 text-on-surface-variant hover:text-on-surface">
            <Icono nombre="close" />
          </button>
        </header>

        <div className="overflow-y-auto p-space-md">
          {consulta.isPending ? (
            <Cargando texto="Buscando inscriptos…" />
          ) : consulta.isError || !datos ? (
            <MensajeError error={consulta.error} reintentar={() => void consulta.refetch()} />
          ) : datos.cantidad === 0 ? (
            <p className="py-space-md text-center font-body-md text-body-md text-on-surface-variant">
              Todavía no se anotó nadie. ¡Sé el primero!
            </p>
          ) : (
            <ol aria-label="Lista de inscriptos" className="flex flex-col divide-y divide-surface-container">
              {datos.inscriptos.map((i, n) => (
                <li key={`${i.nombre}-${n}`} className="flex items-center gap-3 py-2">
                  <span className="w-6 text-right font-label-sm text-label-sm text-outline">{n + 1}</span>
                  <span className="w-8 h-8 shrink-0 flex items-center justify-center bg-surface-container-high font-title-md text-title-md text-secondary">
                    {inicial(i.nombre)}
                  </span>
                  {i.jugador ? (
                    <Link to={`/jugadores/${i.jugador.id}`} onClick={cerrar}
                      className="flex-1 min-w-0 truncate font-body-md text-body-md text-on-surface hover:text-primary hover:underline">
                      {i.nombre}
                    </Link>
                  ) : (
                    <span className="flex-1 min-w-0 truncate font-body-md text-body-md text-on-surface">{i.nombre}</span>
                  )}
                  {!i.jugador && (
                    <span className="shrink-0 font-label-sm text-label-sm uppercase tracking-widest text-secondary">Nuevo</span>
                  )}
                </li>
              ))}
            </ol>
          )}
        </div>

        {datos && (
          <footer className="px-space-md py-space-sm border-t border-[#3f3f46] font-body-sm text-body-sm text-outline">
            Según TopDeck, actualizado {haceCuanto(Date.parse(datos.actualizado))}
          </footer>
        )}
      </div>
    </div>
  )
}
