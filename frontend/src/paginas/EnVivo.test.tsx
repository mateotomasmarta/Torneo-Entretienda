import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { DETALLE_EN_CURSO, detalleDeFecha } from '../mocks/datos'
import { textoRecord } from '../torneo/fecha'
import { renderizarEn } from '../test/renderizar'
import { FECHAS, servidor, url } from '../test/servidor'

const ultimaRonda = DETALLE_EN_CURSO.rondas.at(-1)!
const conMesa = ultimaRonda.partidos.filter((p) => p.mesa !== null)
const enJuego = conMesa.filter((p) => p.resultado === 'EN_JUEGO')

describe('En vivo', () => {
  it('muestra la fecha en curso con su ronda y las mesas en juego', async () => {
    renderizarEn('/en-vivo')
    expect(await screen.findByRole('heading', { level: 1, name: 'Fecha en curso' })).toBeInTheDocument()
    expect(await screen.findByText(`${enJuego.length} / ${conMesa.length}`)).toBeInTheDocument()
    expect(screen.getAllByText(/Ronda 3/).length).toBeGreaterThan(0)
  })

  it('muestra el standing de la fecha con puntos, récord y la mesa de la ronda actual', async () => {
    renderizarEn('/en-vivo')
    const standing = await screen.findByRole('region', { name: 'Standing' })
    const filas = within(await within(standing).findByRole('table')).getAllByRole('row').slice(1)
    expect(filas).toHaveLength(DETALLE_EN_CURSO.standing.length)

    const primero = DETALLE_EN_CURSO.standing[0]
    expect(filas[0]).toHaveTextContent(primero.jugador.nombre)
    expect(filas[0]).toHaveTextContent(`${primero.puntos} pts`)
    expect(filas[0]).toHaveTextContent(textoRecord(primero.record))
    const mesaDelPrimero = ultimaRonda.partidos.find((p) => p.jugadorA.id === primero.jugador.id || p.jugadorB?.id === primero.jugador.id)!
    expect(filas[0]).toHaveTextContent(mesaDelPrimero.mesa ? `Mesa ${mesaDelPrimero.mesa}` : 'Bye')
  })

  it('muestra las mesas de la ronda: a un partido, con ganador, en juego o bye', async () => {
    renderizarEn('/en-vivo')
    const mesas = await screen.findByRole('list', { name: 'Mesas de Ronda 3' })
    const tarjetas = within(mesas).getAllByRole('article')
    expect(tarjetas).toHaveLength(ultimaRonda.partidos.length)

    const terminada = ultimaRonda.partidos.find((p) => p.resultado === 'VICTORIA' || p.resultado === 'DERROTA')
    if (terminada) {
      const tarjeta = within(mesas).getByRole('article', { name: `Mesa ${terminada.mesa}` })
      const ganador = terminada.ganadorId === terminada.jugadorA.id ? terminada.jugadorA : terminada.jugadorB!
      expect(within(tarjeta).getByText('Ganó').closest('div')!.parentElement).toHaveTextContent(ganador.nombre)
    }
    const enJuegoTarjeta = within(mesas).getByRole('article', { name: `Mesa ${enJuego[0].mesa}` })
    expect(enJuegoTarjeta).toHaveTextContent('En juego')
    expect(within(mesas).getByRole('article', { name: 'Bye' })).toHaveTextContent('Pasa con bye')

    // siempre a un partido: nada de games ni BO3
    expect(screen.queryByText(/BO3|game/i)).not.toBeInTheDocument()
  })

  it('se puede ver las mesas de una ronda anterior', async () => {
    renderizarEn('/en-vivo')
    await screen.findByRole('list', { name: 'Mesas de Ronda 3' })
    await userEvent.click(screen.getByRole('tab', { name: 'Ronda 1' }))
    const mesas = screen.getByRole('list', { name: 'Mesas de Ronda 1' })
    expect(within(mesas).queryByText('En juego')).not.toBeInTheDocument()
  })

  it('en mobile se alterna entre standing y mesas', async () => {
    renderizarEn('/en-vivo')
    const mesasTab = await screen.findByRole('tab', { name: /^Mesas$/ })
    expect(screen.getByRole('tab', { name: /Standing provisorio/ })).toHaveAttribute('aria-selected', 'true')
    await userEvent.click(mesasTab)
    expect(mesasTab).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByRole('region', { name: 'Standing' }).className).toContain('hidden')
  })

  it('muestra las otras tiendas de la semana: concluida con su ganador y programada con su horario', async () => {
    renderizarEn('/en-vivo')
    const ganadorDealers = detalleDeFecha(9)!.standing[0].jugador.nombre
    const concluida = (await screen.findByText('Concluida')).closest('a')!
    expect(concluida).toHaveAttribute('href', '/fechas/9')
    await waitFor(() => expect(concluida).toHaveTextContent(`Ganó ${ganadorDealers}`))
    const programada = screen.getByText('Programada').closest('div')!.parentElement!
    expect(programada).toHaveTextContent('Card Citadel')
    expect(programada).toHaveTextContent('19:00')
  })

  it('sin fecha en curso avisa, dice cuál es la próxima y lleva a la última', async () => {
    servidor.use(http.get(url('/api/fechas'), ({ request }) => {
      const estado = new URL(request.url).searchParams.get('estado')
      return HttpResponse.json(estado === 'EN_CURSO' ? [] : FECHAS.filter((f) => !estado || f.estado === estado))
    }))
    renderizarEn('/en-vivo')
    expect(await screen.findByText('No hay ninguna fecha en curso')).toBeInTheDocument()
    expect(await screen.findByText(/La próxima es la de Card Citadel/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Ver la última fecha/ })).toHaveAttribute('href', '/fechas/9')
  })
})
