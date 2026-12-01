import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import { guardarSesion } from '../../api/sesion'
import { FECHAS, NOMBRES } from '../../mocks/datos'
import { renderizarEn } from '../../test/renderizar'

// Todas las pantallas de admin necesitan sesión
beforeEach(() => {
  guardarSesion({ token: 'token-de-ejemplo', tipo: 'Bearer', expiraEn: new Date(Date.now() + 3_600_000).toISOString() })
})

describe('Admin · Fechas', () => {
  it('carga una fecha nueva con link, tienda y semana', async () => {
    renderizarEn('/admin/fechas')
    const alta = await screen.findByRole('region', { name: 'Cargar fecha' })
    await userEvent.type(within(alta).getByPlaceholderText('https://topdeck.gg/event/…'), 'https://topdeck.gg/event/fecha-nueva')
    await userEvent.selectOptions(within(alta).getByRole('combobox'), 'Antigua')
    await userEvent.type(within(alta).getByRole('spinbutton'), '5')
    await userEvent.click(within(alta).getByRole('button', { name: /Validar y cargar fecha/ }))

    const ok = (await screen.findByText(/Fecha cargada/)).closest<HTMLElement>('[role=status]')!
    expect(ok).toHaveTextContent('Fecha cargada: Antigua, semana 5')
    expect(within(ok).getByRole('link', { name: /Ver fecha/ })).toHaveAttribute('href', '/fechas/99')
    expect(within(alta).getByPlaceholderText('https://topdeck.gg/event/…')).toHaveValue('')
  })

  it('muestra el error del back si TopDeck no encuentra el torneo', async () => {
    renderizarEn('/admin/fechas')
    const alta = await screen.findByRole('region', { name: 'Cargar fecha' })
    await userEvent.type(within(alta).getByPlaceholderText('https://topdeck.gg/event/…'), 'esto-no-existe')
    await userEvent.selectOptions(within(alta).getByRole('combobox'), 'Antigua')
    await userEvent.click(within(alta).getByRole('button', { name: /Validar y cargar fecha/ }))
    const error = await screen.findByRole('alert')
    expect(error).toHaveTextContent('Link inválido')
    expect(error).toHaveTextContent('TopDeck no encontró ese torneo')
  })

  it('avisa si el torneo ya está cargado', async () => {
    renderizarEn('/admin/fechas')
    const alta = await screen.findByRole('region', { name: 'Cargar fecha' })
    await userEvent.type(within(alta).getByPlaceholderText('https://topdeck.gg/event/…'), `https://topdeck.gg/event/${FECHAS[1].tid}`)
    await userEvent.selectOptions(within(alta).getByRole('combobox'), 'Antigua')
    await userEvent.click(within(alta).getByRole('button', { name: /Validar y cargar fecha/ }))
    expect(await screen.findByRole('alert')).toHaveTextContent('ya está cargado')
  })

  it('lista las fechas y las sincroniza (no las no jugadas)', async () => {
    renderizarEn('/admin/fechas')
    const lista = await screen.findByRole('region', { name: 'Fechas cargadas' })
    await waitFor(() => expect(within(lista).getAllByRole('listitem')).toHaveLength(FECHAS.length))
    const noJugada = FECHAS.find((f) => f.estado === 'NO_JUGADA')!
    expect(within(lista).getByRole('button', { name: `Sincronizar ${noJugada.tienda} semana ${noJugada.semana}` })).toBeDisabled()

    const f = FECHAS.find((x) => x.estado === 'TERMINADA')!
    await userEvent.click(within(lista).getByRole('button', { name: `Sincronizar ${f.tienda} semana ${f.semana}` }))
    expect(await screen.findByText(/Sincronizada:/)).toHaveTextContent(`Sincronizada: ${f.tienda}, semana ${f.semana}`)
  })

  it('borrar pide confirmación y se puede cancelar', async () => {
    renderizarEn('/admin/fechas')
    const lista = await screen.findByRole('region', { name: 'Fechas cargadas' })
    const f = FECHAS.find((x) => x.estado === 'TERMINADA')!
    await userEvent.click(await within(lista).findByRole('button', { name: `Borrar ${f.tienda} semana ${f.semana}` }))
    const dialogo = screen.getByRole('alertdialog', { name: '¿Borrar esta fecha?' })
    expect(dialogo).toHaveTextContent(`${f.tienda}, semana ${f.semana}`)
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Cancelar' }))
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()

    await userEvent.click(within(lista).getByRole('button', { name: `Borrar ${f.tienda} semana ${f.semana}` }))
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Borrar fecha' }))
    expect(await screen.findByText(/Borrada la fecha de/)).toHaveTextContent(`${f.tienda}, semana ${f.semana}`)
  })

  it('filtra la lista por tienda', async () => {
    renderizarEn('/admin/fechas')
    const lista = await screen.findByRole('region', { name: 'Fechas cargadas' })
    await userEvent.click(await within(within(lista).getByRole('group', { name: 'Filtrar por tienda' })).findByRole('button', { name: 'Antigua' }))
    await waitFor(() => {
      const items = within(lista).getAllByRole('listitem')
      expect(items).toHaveLength(FECHAS.filter((f) => f.tiendaId === 2).length)
      expect(items.every((li) => li.textContent?.includes('Antigua'))).toBe(true)
    })
  })
})

describe('Admin · Semanas', () => {
  it('muestra cada semana con el estado de las tres tiendas y marca una no jugada', async () => {
    renderizarEn('/admin/semanas')
    const estado = await screen.findByRole('region', { name: 'Estado de las semanas' })
    const filas = within(await within(estado).findByRole('table')).getAllByRole('row').slice(1)
    expect(filas.map((f) => within(f).getByRole('rowheader').textContent)).toEqual(['Semana 4', 'Semana 3', 'Semana 2', 'Semana 1'])

    // En la semana 1 Antigua no tiene fecha
    await userEvent.click(within(filas[3]).getByRole('button', { name: 'No se jugó' }))
    const dialogo = screen.getByRole('alertdialog', { name: '¿Marcar como no jugada?' })
    expect(dialogo).toHaveTextContent('Antigua no hizo su fecha en la semana 1')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Marcar no jugada' }))
    expect(await screen.findByText(/quedó como no jugada/)).toHaveTextContent('Antigua quedó como no jugada en la semana 1')
  })

  it('crear una semana que ya existe muestra el error; una nueva sale bien', async () => {
    renderizarEn('/admin/semanas')
    const crear = await screen.findByRole('region', { name: 'Nueva semana' })
    await userEvent.type(within(crear).getByRole('spinbutton'), '2')
    await userEvent.click(within(crear).getByRole('button', { name: /Crear semana/ }))
    expect(await screen.findByRole('alert')).toHaveTextContent('La semana 2 ya existe')

    await userEvent.clear(within(crear).getByRole('spinbutton'))
    await userEvent.type(within(crear).getByRole('spinbutton'), '7')
    await userEvent.click(within(crear).getByRole('button', { name: /Crear semana/ }))
    expect(await screen.findByText(/creada/)).toHaveTextContent('Semana 7 creada')
  })

  it('no deja borrar una semana con fechas', async () => {
    renderizarEn('/admin/semanas')
    const borrar = await screen.findByRole('region', { name: 'Borrar semana vacía' })
    await userEvent.type(within(borrar).getByRole('spinbutton'), '3')
    await userEvent.click(within(borrar).getByRole('button', { name: /Borrar semana/ }))
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Borrar semana' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('tiene fechas')
  })
})

describe('Admin · Jugadores', () => {
  it('une dos jugadores eligiéndolos con el buscador y confirmando', async () => {
    renderizarEn('/admin/jugadores')
    const unir = await screen.findByRole('region', { name: 'Unir jugadores duplicados' })
    const boton = within(unir).getByRole('button', { name: /Unir jugadores/ })
    expect(boton).toBeDisabled()

    await userEvent.type(within(unir).getByRole('searchbox', { name: /Buscar cuenta duplicada/ }), 'sofia')
    await userEvent.click(await within(unir).findByRole('button', { name: /Sofía Bravo/ }))
    await userEvent.type(within(unir).getByRole('searchbox', { name: /Buscar cuenta principal/ }), 'rodrigo')
    await userEvent.click(await within(unir).findByRole('button', { name: /Rodrigo Alarcón/ }))
    expect(boton).toBeEnabled()

    await userEvent.click(boton)
    const dialogo = screen.getByRole('alertdialog', { name: '¿Unir estos jugadores?' })
    expect(dialogo).toHaveTextContent('Sofía Bravo pasa a contarse como Rodrigo Alarcón')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Unir' }))
    expect(await screen.findByText(/ahora se cuenta como/)).toHaveTextContent('Sofía Bravo ahora se cuenta como Rodrigo Alarcón')
  })

  it('lista las cuentas unidas y las separa', async () => {
    renderizarEn('/admin/jugadores')
    const unidos = await screen.findByRole('region', { name: 'Cuentas unidas' })
    const item = await within(unidos).findByRole('listitem')
    expect(item).toHaveTextContent(`${NOMBRES[15]}(td-16)`)
    expect(within(item).getByRole('link', { name: NOMBRES[0] })).toHaveAttribute('href', '/jugadores/1')

    await userEvent.click(within(item).getByRole('button', { name: /Separar/ }))
    await userEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Separar' }))
    expect(await screen.findByText(/vuelve a contarse por separado/)).toHaveTextContent(`${NOMBRES[15]} vuelve a contarse por separado`)
  })
})
