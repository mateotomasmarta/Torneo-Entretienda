// Banner "En vivo": design/stitch/inicio_tabla_general (Live Tournament Marquee Rail) y su versión mobile.
// Solo aparece si hay una fecha en curso.

import { Link } from 'react-router'
import { useFecha, useFechasEnCurso } from '../api/consultas'
import { Icono } from '../ui/Icono'

export function BannerEnVivo() {
  const { data: enCurso } = useFechasEnCurso()
  const fecha = enCurso?.[0]
  const { data: detalle } = useFecha(fecha?.id, { enVivo: true })
  if (!fecha) return null

  const ultima = detalle?.rondas.at(-1)
  const mesasEnJuego = ultima?.partidos.filter((p) => p.resultado === 'EN_JUEGO').length ?? 0
  const otras = (enCurso?.length ?? 1) - 1
  const ronda = ultima ? (/^\d+$/.test(ultima.etiqueta) ? `Ronda ${ultima.etiqueta}` : ultima.etiqueta) : 'Por empezar'

  return (
    <section aria-label="Fecha en vivo" className="w-full bg-surface-container-lowest relative overflow-hidden py-3">
      <div className="absolute inset-0 bg-gradient-to-r from-primary-container/15 via-secondary/5 to-transparent pointer-events-none" />
      <div className="contenedor flex items-center justify-between gap-space-sm relative z-10">
        <div className="flex items-center gap-3 min-w-0">
          <div className="relative flex items-center justify-center w-8 h-8 shrink-0 bg-surface-container-high rounded-full shadow-[0_0_12px_rgba(255,107,43,0.35)]">
            <Icono nombre="local_fire_department" relleno className="text-primary-container animate-pulse" />
            <span className="absolute -top-0.5 -right-0.5 w-2 h-2 rounded-full bg-secondary animate-ping" />
          </div>
          <div className="flex flex-col sm:flex-row sm:items-center sm:gap-2 min-w-0">
            <span className="font-label-md text-label-md uppercase tracking-widest text-primary-container font-bold">
              En vivo<span className="sm:hidden"> • {fecha.tienda}</span>
            </span>
            <span className="hidden sm:inline text-outline-variant font-body-sm">•</span>
            <span className="font-body-sm text-body-sm sm:font-headline-sm sm:text-headline-sm text-on-surface tracking-wide truncate">
              <span className="hidden sm:inline">{fecha.tienda} — </span>
              {ronda}
              {otras > 0 && <span className="text-outline"> (+{otras} más)</span>}
            </span>
          </div>
        </div>
        <div className="flex items-center gap-4 shrink-0">
          {mesasEnJuego > 0 && (
            <span className="hidden md:flex items-center gap-2 text-on-surface-variant font-body-sm text-body-sm">
              <span className="w-1.5 h-1.5 rounded-full bg-secondary-fixed-dim" />
              {mesasEnJuego} {mesasEnJuego === 1 ? 'mesa en juego' : 'mesas en juego'}
            </span>
          )}
          <Link
            to="/en-vivo"
            className="group px-2.5 py-1.5 sm:px-4 sm:py-2 bg-primary-container hover:bg-inverse-primary text-on-primary font-label-sm text-label-sm sm:font-label-md sm:text-label-md uppercase tracking-wider flex items-center gap-2 shadow-brasa-fuerte transition-all duration-300"
          >
            <span>Ver<span className="hidden sm:inline"> fecha en vivo</span></span>
            <Icono nombre="bolt" className="text-[16px] group-hover:translate-x-0.5 transition-transform" />
          </Link>
        </div>
      </div>
    </section>
  )
}
