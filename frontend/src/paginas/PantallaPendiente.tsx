import type { ReactNode } from 'react'
import { useTitulo } from '../layout/useTitulo'
import { Divisor } from '../ui/Divisor'

/**
 * Lugar reservado para una pantalla que todavía no se armó. Indica de qué export de Stitch sale.
 * Se reemplaza al atacar cada pantalla.
 */
export function PantallaPendiente({ titulo, stitch, children }: { titulo: string; stitch: string[]; children?: ReactNode }) {
  useTitulo(titulo)
  return (
    <section className="contenedor py-space-xl flex flex-col gap-space-md">
      <span className="font-label-sm text-label-sm uppercase tracking-widest text-secondary">En construcción</span>
      <h1 className="font-headline-lg-mobile text-headline-lg-mobile md:font-headline-lg md:text-headline-lg text-on-surface">{titulo}</h1>
      <Divisor />
      <p className="font-body-md text-body-md text-on-surface-variant">
        Diseño de referencia:{' '}
        {stitch.map((s, i) => (
          <span key={s}>
            {i > 0 && ', '}
            <code className="text-primary">design/stitch/{s}</code>
          </span>
        ))}
      </p>
      {children}
    </section>
  )
}
