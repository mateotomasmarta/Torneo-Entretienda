// Links para llegar a una dirección. En el celular abren la app (Google Maps o Waze) si está instalada.

export const linkGoogleMaps = (direccion: string) =>
  `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(direccion)}`

export const linkWaze = (direccion: string) =>
  `https://waze.com/ul?q=${encodeURIComponent(direccion)}&navigate=yes`
