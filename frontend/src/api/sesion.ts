// Sesión del panel: el JWT del login, con el rol (admin o tienda). Se guarda en sessionStorage (se borra
// al cerrar la pestaña) y en memoria como respaldo si el navegador bloquea el storage.

import type { LoginRespuesta, Rol } from './tipos'

const CLAVE = 'torneo.sesion'

export interface Sesion {
  token: string
  expiraEn: string
  rol: Rol
  /** Solo para los usuarios de tienda. */
  tienda: { id: number; nombre: string } | null
}

let enMemoria: Sesion | null = null
const oyentes = new Set<() => void>()

function avisar() {
  oyentes.forEach((f) => f())
}

export function leerSesion(): Sesion | null {
  let sesion = enMemoria
  try {
    const guardada = sessionStorage.getItem(CLAVE)
    if (guardada) sesion = JSON.parse(guardada) as Sesion
  } catch {
    // storage bloqueado o dato corrupto: queda lo de memoria
  }
  if (sesion && Date.parse(sesion.expiraEn) <= Date.now()) {
    cerrarSesion()
    return null
  }
  // las sesiones de antes de los usuarios de tienda eran todas de admin
  return sesion && { ...sesion, rol: sesion.rol ?? 'ADMIN', tienda: sesion.tienda ?? null }
}

export function guardarSesion(login: Pick<LoginRespuesta, 'token' | 'expiraEn'> & Partial<LoginRespuesta>) {
  enMemoria = { token: login.token, expiraEn: login.expiraEn, rol: login.rol ?? 'ADMIN', tienda: login.tienda ?? null }
  try {
    sessionStorage.setItem(CLAVE, JSON.stringify(enMemoria))
  } catch {
    // sin storage, alcanza con memoria
  }
  avisar()
}

export function cerrarSesion() {
  const habia = enMemoria !== null || tieneGuardada()
  enMemoria = null
  try {
    sessionStorage.removeItem(CLAVE)
  } catch {
    // nada
  }
  if (habia) avisar()
}

function tieneGuardada() {
  try {
    return sessionStorage.getItem(CLAVE) !== null
  } catch {
    return false
  }
}

/** Para useSyncExternalStore: avisa cuando se inicia o se cierra la sesión. */
export function suscribirSesion(oyente: () => void) {
  oyentes.add(oyente)
  return () => {
    oyentes.delete(oyente)
  }
}
