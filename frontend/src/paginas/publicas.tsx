// Pantallas públicas que todavía son lugares reservados: se arman una por una a partir de Stitch.

import { PantallaPendiente } from './PantallaPendiente'

export function Buscar() {
  return <PantallaPendiente titulo="Buscar jugador" stitch={['buscador_de_jugadores', 'buscador_de_jugadores_mobile']} />
}


export function CaraACara() {
  return <PantallaPendiente titulo="Cara a cara" stitch={['cara_a_cara_comparador_de_jugadores']} />
}
