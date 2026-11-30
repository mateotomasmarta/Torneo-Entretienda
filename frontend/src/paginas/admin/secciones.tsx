// Secciones del panel admin. Lugares reservados: se arman a partir de design/stitch/panel_de_administraci_n.

import { PantallaPendiente } from '../PantallaPendiente'

const PANEL = ['panel_de_administraci_n']

export function AdminFechas() {
  return <PantallaPendiente titulo="Fechas" stitch={PANEL} />
}

export function AdminSemanas() {
  return <PantallaPendiente titulo="Semanas" stitch={PANEL} />
}

export function AdminJugadores() {
  return <PantallaPendiente titulo="Jugadores" stitch={PANEL} />
}
