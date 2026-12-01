// Back simulado: lo usan el modo mock de desarrollo y los tests.

import { delay, http, HttpResponse } from 'msw'
import { API_URL } from '../api/cliente'
import type { AltaFecha, EstadoFecha, Fecha, FechaAdmin, Inscriptos, JugadorUnido } from '../api/tipos'
import { detalleDeFecha, FECHAS, NOMBRES, TABLA_GENERAL, TABLAS_TIENDA, TIENDAS } from './datos'
import { buscarJugadores, caraACara, existeJugador, partidosDe, perfilDe } from './jugadores'

export const url = (ruta: string) => API_URL + ruta

/** Inscriptos de la fecha próxima: tres que ya jugaron y una nueva. */
export const INSCRIPTOS_DE_EJEMPLO: Inscriptos = {
  cantidad: 4,
  inscriptos: [
    { nombre: NOMBRES[1], jugador: { id: 2, nombre: NOMBRES[1] } },
    { nombre: NOMBRES[0], jugador: { id: 1, nombre: NOMBRES[0] } },
    { nombre: NOMBRES[2], jugador: { id: 3, nombre: NOMBRES[2] } },
    { nombre: 'Valentina Nueva', jugador: null },
  ].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es')),
  actualizado: '2026-12-04T18:00:00Z',
}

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
      const detalle = detalleDeFecha(Number(params.id))
      return detalle ? HttpResponse.json(detalle) : noEncontrado(`No existe la fecha ${params.id}`)
    }),
    http.get(url('/api/fechas/:id/inscriptos'), async ({ params }) => {
      await esperar()
      const f = FECHAS.find((x) => x.id === Number(params.id))
      if (!f) return noEncontrado(`No existe la fecha ${params.id}`)
      if (f.estado !== 'PROXIMA') {
        return HttpResponse.json({ title: 'Dato inválido', status: 400,
          detail: 'La inscripción solo está abierta en las fechas próximas' }, { status: 400 })
      }
      return HttpResponse.json(INSCRIPTOS_DE_EJEMPLO)
    }),
    http.get(url('/api/jugadores'), async ({ request }) => {
      await esperar()
      return HttpResponse.json(buscarJugadores(new URL(request.url).searchParams.get('buscar') ?? ''))
    }),
    http.get(url('/api/jugadores/:id'), async ({ params }) => {
      await esperar()
      const perfil = perfilDe(Number(params.id))
      return perfil ? HttpResponse.json(perfil) : noEncontrado(`No existe el jugador ${params.id}`)
    }),
    http.get(url('/api/jugadores/:id/partidos'), async ({ params, request }) => {
      await esperar()
      const id = Number(params.id)
      if (!existeJugador(id)) return noEncontrado(`No existe el jugador ${params.id}`)
      const q = new URL(request.url).searchParams
      return HttpResponse.json(partidosDe(id, {
        tienda: q.get('tienda') ? Number(q.get('tienda')) : undefined,
        fecha: q.get('fecha') ? Number(q.get('fecha')) : undefined,
      }))
    }),
    http.get(url('/api/jugadores/:id/vs/:rivalId'), async ({ params }) => {
      await esperar()
      const id = Number(params.id), rival = Number(params.rivalId)
      if (!existeJugador(id) || !existeJugador(rival)) return noEncontrado('No existe el jugador')
      if (id === rival) {
        return HttpResponse.json({ title: 'Dato inválido', status: 400, detail: 'Son el mismo jugador' }, { status: 400 })
      }
      return HttpResponse.json(caraACara(id, rival))
    }),
    ...handlersAdmin(esperar),
  ]
}

// ------------------------------------------------------------------- admin
// Sin estado: responden como el back pero no cambian los datos de ejemplo.

const invalido = (detail: string, title = 'Dato inválido') =>
  HttpResponse.json({ type: 'about:blank', title, status: 400, detail }, { status: 400 })

/** Las rutas de admin piden el JWT, como el back real. */
const sinToken = (request: Request) =>
  !request.headers.get('Authorization')?.startsWith('Bearer ')
    ? HttpResponse.json({ title: 'No autorizado', status: 401, detail: 'Falta el token de admin o es inválido o está vencido.' }, { status: 401 })
    : null

function fechaAdmin(f: Fecha): FechaAdmin {
  return {
    id: f.id, tid: f.tid, tiendaId: f.tiendaId, tienda: f.tienda, semana: f.semana, dia: f.dia, inicio: f.inicio,
    estado: f.estado, definitiva: !f.provisoria, ultimaSincronizacion: f.ultimaSincronizacion, cargadaPor: 'admin',
  }
}

export const UNIDOS_DE_EJEMPLO: JugadorUnido[] = [
  { id: 16, topdeckId: 'td-16', nombre: NOMBRES[15], principal: { id: 1, nombre: NOMBRES[0] } },
]

function handlersAdmin(esperar: () => Promise<void> | undefined) {
  return [
    http.post(url('/api/auth/login'), async ({ request }) => {
      await esperar()
      const { password } = (await request.json()) as { username: string; password: string }
      if (password === 'mala') {
        return HttpResponse.json({ title: 'No autorizado', status: 401, detail: 'Usuario o contraseña incorrectos' }, { status: 401 })
      }
      return HttpResponse.json({ token: 'token-de-ejemplo', tipo: 'Bearer', expiraEn: new Date(Date.now() + 12 * 3_600_000).toISOString() })
    }),
    http.post(url('/api/admin/fechas'), async ({ request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const { link, tiendaId, semana } = (await request.json()) as AltaFecha
      if (link.includes('no-existe')) return invalido('TopDeck no encontró ese torneo. Revisá el link o el TID.', 'Link inválido')
      const tid = link.split('/').filter(Boolean).at(-1)!.split('?')[0]
      if (FECHAS.some((f) => f.tid === tid)) return invalido(`El torneo ${tid} ya está cargado`)
      const tienda = TIENDAS.find((t) => t.id === tiendaId)!
      return HttpResponse.json(fechaAdmin({
        id: 99, tid, tiendaId, tienda: tienda.nombre, semana, dia: '2026-11-28', inicio: '2026-11-28T22:00:00Z',
        estado: 'TERMINADA', provisoria: false, ultimaSincronizacion: new Date().toISOString(),
      }), { status: 201 })
    }),
    http.post(url('/api/admin/fechas/:id/sync'), async ({ params, request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const f = FECHAS.find((x) => x.id === Number(params.id))
      if (!f) return noEncontrado(`No existe la fecha ${params.id}`)
      if (f.estado === 'NO_JUGADA') return invalido('Una fecha no jugada no tiene torneo en TopDeck para sincronizar')
      return HttpResponse.json(fechaAdmin({ ...f, ultimaSincronizacion: new Date().toISOString() }))
    }),
    http.delete(url('/api/admin/fechas/:id'), async ({ params, request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      return FECHAS.some((x) => x.id === Number(params.id))
        ? new HttpResponse(null, { status: 204 })
        : noEncontrado(`No existe la fecha ${params.id}`)
    }),
    http.post(url('/api/admin/semanas'), async ({ request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const { numero } = (await request.json()) as { numero: number }
      if (FECHAS.some((f) => f.semana === numero)) return invalido(`La semana ${numero} ya existe`)
      return HttpResponse.json({ id: 50 + numero, numero }, { status: 201 })
    }),
    http.delete(url('/api/admin/semanas/:numero'), async ({ params, request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const numero = Number(params.numero)
      if (FECHAS.some((f) => f.semana === numero)) return invalido(`La semana ${numero} tiene fechas: primero hay que borrarlas`)
      return numero > 20 ? noEncontrado(`No existe la semana ${numero}`) : new HttpResponse(null, { status: 204 })
    }),
    http.post(url('/api/admin/semanas/:numero/no-jugada'), async ({ params, request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const semana = Number(params.numero)
      const { tiendaId } = (await request.json()) as { tiendaId: number }
      const tienda = TIENDAS.find((t) => t.id === tiendaId)!
      if (FECHAS.some((f) => f.semana === semana && f.tiendaId === tiendaId)) {
        return invalido(`La semana ${semana} ya tiene una fecha de ${tienda.nombre}`)
      }
      return HttpResponse.json(fechaAdmin({
        id: 98, tid: null, tiendaId, tienda: tienda.nombre, semana, dia: null, inicio: null,
        estado: 'NO_JUGADA', provisoria: false, ultimaSincronizacion: null,
      }), { status: 201 })
    }),
    http.get(url('/api/admin/jugadores/unidos'), async ({ request }) => {
      await esperar()
      return sinToken(request) ?? HttpResponse.json(UNIDOS_DE_EJEMPLO)
    }),
    http.post(url('/api/admin/jugadores/merge'), async ({ request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const { origenId, destinoId } = (await request.json()) as { origenId: number; destinoId: number }
      if (origenId === destinoId) return invalido('No se puede unir un jugador consigo mismo')
      return HttpResponse.json({ id: origenId, topdeckId: `td-${origenId}`, nombre: NOMBRES[origenId - 1], unidoAId: destinoId })
    }),
    http.post(url('/api/admin/jugadores/:id/separar'), async ({ params, request }) => {
      await esperar()
      const falta = sinToken(request)
      if (falta) return falta
      const id = Number(params.id)
      return HttpResponse.json({ id, topdeckId: `td-${id}`, nombre: NOMBRES[id - 1], unidoAId: null })
    }),
  ]
}
