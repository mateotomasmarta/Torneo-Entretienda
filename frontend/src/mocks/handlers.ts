// Back simulado: lo usan el modo mock de desarrollo y los tests.

import { delay, http, HttpResponse } from 'msw'
import { API_URL } from '../api/cliente'
import type { EstadoFecha } from '../api/tipos'
import { DETALLE_EN_CURSO, FECHAS, TABLA_GENERAL, TABLAS_TIENDA, TIENDAS } from './datos'

export const url = (ruta: string) => API_URL + ruta

const noEncontrado = (detail: string) =>
  HttpResponse.json({ type: 'about:blank', title: 'No encontrado', status: 404, detail }, { status: 404 })

/** @param espera simula la latencia del back (0 en los tests). */
export function crearHandlers(espera = 0) {
  const esperar = () => (espera > 0 ? delay(espera) : undefined)
  return [
    http.get(url('/api/tiendas'), async () => {
      await esperar()
      return HttpResponse.json(TIENDAS)
    }),
    http.get(url('/api/tablas/general'), async () => {
      await esperar()
      return HttpResponse.json(TABLA_GENERAL)
    }),
    http.get(url('/api/tablas/tiendas/:id'), async ({ params }) => {
      await esperar()
      const tabla = TABLAS_TIENDA[Number(params.id)]
      return tabla ? HttpResponse.json(tabla) : noEncontrado(`No existe la tienda ${params.id}`)
    }),
    http.get(url('/api/fechas'), async ({ request }) => {
      await esperar()
      const q = new URL(request.url).searchParams
      const tienda = q.get('tienda'), semana = q.get('semana'), estado = q.get('estado') as EstadoFecha | null
      return HttpResponse.json(FECHAS.filter((f) =>
        (!tienda || f.tiendaId === Number(tienda)) && (!semana || f.semana === Number(semana)) && (!estado || f.estado === estado)))
    }),
    http.get(url('/api/fechas/:id'), async ({ params }) => {
      await esperar()
      return Number(params.id) === DETALLE_EN_CURSO.fecha.id
        ? HttpResponse.json(DETALLE_EN_CURSO)
        : noEncontrado(`No existe la fecha ${params.id}`)
    }),
  ]
}
