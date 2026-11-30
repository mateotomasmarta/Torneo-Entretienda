// Datos de ejemplo para desarrollar sin el back (npm run dev:mock) y para los tests.
// Inventados: no son jugadores reales.

import type { Fecha, FechaDetalle, FilaTabla, Tabla, Tienda } from '../api/tipos'

export const TIENDAS: Tienda[] = [
  { id: 1, nombre: 'Magic Dealers', regla: 'DEALERS' },
  { id: 2, nombre: 'Antigua', regla: 'ANTIGUA' },
  { id: 3, nombre: 'Card Citadel', regla: 'CITADEL' },
]

const NOMBRES = [
  'Rodrigo Alarcón', 'Ignacio Valdés', 'Sofía Bravo', 'Cristóbal Morán', 'Matías Ríos', 'Valeria Morales',
  'Guillermo Arancibia', 'Tomás Vera', 'Andrés Soto', 'Felipe Donoso', 'Camila Zúñiga', 'Álvaro Pizarro',
  'Lucía Fernández', 'Diego Méndez', 'Martina Gómez', 'Joaquín Sosa',
]

/** Arma filas con posiciones compartidas cuando empatan en total y promedio (1, 2, 2, 4). */
function filas(datos: [number, number, number | null][]): FilaTabla[] {
  return datos.map(([total, fechas, omw], i) => {
    const anterior = datos[i - 1]
    let posicion = i + 1
    if (anterior && anterior[0] === total && anterior[2] === omw) {
      // misma posición que el anterior
      posicion = datos.findIndex(([t, , o]) => t === total && o === omw) + 1
    }
    return { posicion, jugador: { id: i + 1, nombre: NOMBRES[i] }, fechasJugadas: fechas, total, promedioOponente: omw }
  })
}

export const TABLA_GENERAL: Tabla = {
  tiendaId: null, tienda: null, regla: null, provisoria: true,
  filas: filas([
    [36, 9, 0.684], [33, 9, 0.641], [31, 8, 0.618], [28, 9, 0.592], [27, 7, 0.587], [25, 8, 0.573],
    [24, 9, 0.56], [22, 6, 0.549], [21, 7, 0.532], [21, 7, 0.532], [18, 5, 0.51], [15, 6, 0.498],
    [12, 4, 0.47], [9, 3, 0.455], [6, 2, null], [3, 1, 0.4],
  ]),
}

export const TABLAS_TIENDA: Record<number, Tabla> = {
  1: {
    tiendaId: 1, tienda: 'Magic Dealers', regla: 'DEALERS', provisoria: false,
    filas: filas([[16, 3, 0.66], [15, 3, 0.62], [13, 3, 0.6], [12, 2, 0.58], [10, 3, 0.55], [9, 2, 0.5], [7, 2, 0.49], [4, 1, 0.45]]),
  },
  2: {
    tiendaId: 2, tienda: 'Antigua', regla: 'ANTIGUA', provisoria: true,
    filas: filas([[12, 1, 0.7], [12, 1, 0.7], [9, 1, 0.61], [9, 1, 0.57], [6, 1, 0.52], [6, 1, 0.5], [3, 1, null]]),
  },
  3: {
    tiendaId: 3, tienda: 'Card Citadel', regla: 'CITADEL', provisoria: false,
    filas: filas([[15, 3, 0.63], [12, 3, 0.6], [12, 2, 0.58], [9, 3, 0.55], [6, 2, 0.51], [3, 1, 0.44]]),
  },
}

function fecha(id: number, tiendaId: number, semana: number, dia: string, estado: Fecha['estado']): Fecha {
  const tienda = TIENDAS.find((t) => t.id === tiendaId)!
  return {
    id, tid: estado === 'NO_JUGADA' ? null : `lairen-${tienda.regla.toLowerCase()}-s${semana}`, tiendaId,
    tienda: tienda.nombre, semana, dia, inicio: `${dia}T22:00:00Z`, estado,
    provisoria: estado !== 'TERMINADA' && estado !== 'NO_JUGADA', ultimaSincronizacion: `${dia}T23:30:00Z`,
  }
}

/** De la más reciente a la más vieja, como las devuelve el back. */
export const FECHAS: Fecha[] = [
  fecha(11, 3, 4, '2026-12-04', 'PROXIMA'),
  fecha(10, 2, 4, '2026-11-24', 'EN_CURSO'),
  fecha(9, 1, 4, '2026-11-23', 'TERMINADA'),
  fecha(8, 3, 3, '2026-11-20', 'TERMINADA'),
  fecha(7, 2, 3, '2026-11-17', 'TERMINADA'),
  fecha(6, 1, 3, '2026-11-16', 'TERMINADA'),
  fecha(5, 3, 2, '2026-11-13', 'TERMINADA'),
  fecha(4, 2, 2, '2026-11-10', 'NO_JUGADA'),
  fecha(3, 1, 2, '2026-11-09', 'TERMINADA'),
  fecha(2, 3, 1, '2026-11-06', 'TERMINADA'),
  fecha(1, 1, 1, '2026-11-02', 'TERMINADA'),
]

const ref = (i: number) => ({ id: i, nombre: NOMBRES[i - 1] })

export const DETALLE_EN_CURSO: FechaDetalle = {
  fecha: FECHAS.find((f) => f.estado === 'EN_CURSO')!,
  rondaActual: 3,
  standing: [],
  rondas: [
    { ronda: 1, etiqueta: '1', partidos: [] },
    { ronda: 2, etiqueta: '2', partidos: [] },
    {
      ronda: 3, etiqueta: '3', partidos: [
        { mesa: 1, jugadorA: ref(1), jugadorB: ref(2), ganadorId: null, resultado: 'EN_JUEGO', gamesGanador: null, gamesPerdedor: null },
        { mesa: 2, jugadorA: ref(3), jugadorB: ref(4), ganadorId: 3, resultado: 'VICTORIA', gamesGanador: 2, gamesPerdedor: 1 },
        { mesa: 3, jugadorA: ref(5), jugadorB: ref(6), ganadorId: null, resultado: 'EN_JUEGO', gamesGanador: null, gamesPerdedor: null },
        { mesa: 4, jugadorA: ref(7), jugadorB: ref(8), ganadorId: null, resultado: 'EN_JUEGO', gamesGanador: null, gamesPerdedor: null },
      ],
    },
  ],
}
