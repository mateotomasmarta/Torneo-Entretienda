import { useEffect, useState } from 'react'

/** El valor, pero recién cuando deja de cambiar por `ms` (para no buscar en cada tecla). */
export function useDemorado<T>(valor: T, ms = 250): T {
  const [demorado, setDemorado] = useState(valor)
  useEffect(() => {
    const t = setTimeout(() => setDemorado(valor), ms)
    return () => clearTimeout(t)
  }, [valor, ms])
  return demorado
}
