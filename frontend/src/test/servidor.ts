// Back simulado con MSW para los tests. Cada test puede pisar un handler con servidor.use(...).

import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { API_URL } from '../api/cliente'
import type { Fecha, Tienda } from '../api/tipos'

export const url = (ruta: string) => API_URL + ruta

export const TIENDAS: Tienda[] = [
  { id: 1, nombre: 'Magic Dealers', regla: 'DEALERS' },
  { id: 2, nombre: 'Antigua', regla: 'ANTIGUA' },
  { id: 3, nombre: 'Card Citadel', regla: 'CITADEL' },
]

export const FECHA_EN_CURSO: Fecha = {
  id: 7, tid: 'fecha-7', tiendaId: 2, tienda: 'Antigua', semana: 3, dia: '2026-11-24',
  inicio: '2026-11-24T22:00:00Z', estado: 'EN_CURSO', provisoria: true, ultimaSincronizacion: '2026-11-24T23:00:00Z',
}

export const servidor = setupServer(
  http.get(url('/api/tiendas'), () => HttpResponse.json(TIENDAS)),
  http.get(url('/api/fechas'), () => HttpResponse.json([])),
)
