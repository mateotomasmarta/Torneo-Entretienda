import { useSyncExternalStore } from 'react'
import { leerSesion, suscribirSesion } from './sesion'

/** true si hay un admin logueado con el token vigente. Se actualiza solo al entrar o salir. */
export function useHaySesion() {
  return useSyncExternalStore(suscribirSesion, () => leerSesion() !== null)
}
