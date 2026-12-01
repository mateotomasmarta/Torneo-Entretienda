import { useMemo, useSyncExternalStore } from 'react'
import { leerSesion, suscribirSesion, type Sesion } from './sesion'

/** true si hay alguien logueado (admin o tienda) con el token vigente. Se actualiza solo al entrar o salir. */
export function useHaySesion() {
  return useSyncExternalStore(suscribirSesion, () => leerSesion() !== null)
}

/** Rol y tienda del que está logueado, o null. */
export function useSesion(): Pick<Sesion, 'rol' | 'tienda'> | null {
  // el snapshot es un texto para que no cambie de identidad en cada lectura
  const clave = useSyncExternalStore(suscribirSesion, () => {
    const s = leerSesion()
    return s ? JSON.stringify({ rol: s.rol, tienda: s.tienda }) : ''
  })
  return useMemo(() => (clave ? (JSON.parse(clave) as Pick<Sesion, 'rol' | 'tienda'>) : null), [clave])
}
