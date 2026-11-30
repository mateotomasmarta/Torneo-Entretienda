import { useEffect, useId, useRef, useState } from 'react'

/** Estado de un menú desplegable: se cierra al hacer clic afuera o con Escape (y devuelve el foco al botón). */
export function useDesplegable() {
  const [abierto, setAbierto] = useState(false)
  const contenedor = useRef<HTMLDivElement>(null)
  const boton = useRef<HTMLButtonElement>(null)
  const id = useId()

  useEffect(() => {
    if (!abierto) return
    const clicAfuera = (e: MouseEvent) => {
      if (!contenedor.current?.contains(e.target as Node)) setAbierto(false)
    }
    const tecla = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setAbierto(false)
        boton.current?.focus()
      }
    }
    document.addEventListener('mousedown', clicAfuera)
    document.addEventListener('keydown', tecla)
    return () => {
      document.removeEventListener('mousedown', clicAfuera)
      document.removeEventListener('keydown', tecla)
    }
  }, [abierto])

  return {
    abierto,
    cerrar: () => setAbierto(false),
    alternar: () => setAbierto((a) => !a),
    contenedor,
    boton,
    /** Props para el botón que abre el menú. */
    propsBoton: { 'aria-haspopup': true, 'aria-expanded': abierto, 'aria-controls': id } as const,
    idMenu: id,
  }
}
