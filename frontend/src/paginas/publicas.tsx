// Pantallas públicas. Por ahora son lugares reservados: se arman una por una a partir de Stitch.

import { PantallaPendiente } from './PantallaPendiente'

export function Inicio() {
  return <PantallaPendiente titulo="Tabla general" stitch={['inicio_tabla_general', 'inicio_tabla_general_mobile']} />
}

export function TablaTienda() {
  return <PantallaPendiente titulo="Tabla de tienda" stitch={['tabla_de_tienda_antigua', 'tabla_de_tienda_antigua_mobile']} />
}

export function EnVivo() {
  return <PantallaPendiente titulo="En vivo" stitch={['torneo_en_vivo', 'torneo_en_vivo_mobile']} />
}

export function Fechas() {
  return <PantallaPendiente titulo="Fechas" stitch={['torneo_en_vivo']} />
}

export function DetalleFecha() {
  return <PantallaPendiente titulo="Detalle de fecha" stitch={['torneo_en_vivo', 'torneo_en_vivo_mobile']} />
}

export function Buscar() {
  return <PantallaPendiente titulo="Buscar jugador" stitch={['buscador_de_jugadores', 'buscador_de_jugadores_mobile']} />
}

export function Perfil() {
  return <PantallaPendiente titulo="Perfil de jugador" stitch={['perfil_de_jugador_mateo_silva', 'perfil_de_jugador_mobile']} />
}

export function CaraACara() {
  return <PantallaPendiente titulo="Cara a cara" stitch={['cara_a_cara_comparador_de_jugadores']} />
}
