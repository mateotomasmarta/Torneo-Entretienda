import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { guardarSesion } from '../api/sesion'
import { renderizarEn } from '../test/renderizar'
import { FECHA_EN_CURSO, servidor, url } from '../test/servidor'

describe('layout público', () => {
  it('muestra la navegación, la atribución a TopDeck y el acceso al panel', async () => {
    renderizarEn('/')
    const navs = screen.getAllByRole('navigation', { name: 'Principal' })
    expect(navs.length).toBeGreaterThan(0)
    for (const seccion of ['Inicio', 'En vivo', 'Fechas', 'Buscar']) {
      expect(within(navs[0]).getByRole('link', { name: new RegExp(seccion, 'i') })).toBeInTheDocument()
    }
    expect(screen.getByRole('link', { name: 'TopDeck.gg' })).toHaveAttribute('href', 'https://topdeck.gg')
    expect(screen.getByRole('link', { name: /panel admin/i })).toHaveAttribute('href', '/admin')
    expect(await screen.findByText('Servidor activo')).toBeInTheDocument()
  })

  it('las chips del header llevan a la tabla de cada tienda', async () => {
    renderizarEn('/')
    expect(await screen.findByRole('link', { name: 'Antigua' })).toHaveAttribute('href', '/tiendas/2')
  })

  it('el buscador del header lleva a /buscar con el texto', async () => {
    const { router } = renderizarEn('/')
    await userEvent.type(screen.getByPlaceholderText('Buscar jugador...'), 'ana{Enter}')
    expect(router.state.location.pathname).toBe('/buscar')
    expect(router.state.location.search).toBe('?q=ana')
  })

  it('el punto de "en vivo" late solo si hay una fecha en curso', async () => {
    servidor.use(http.get(url('/api/fechas'), () => HttpResponse.json([FECHA_EN_CURSO])))
    renderizarEn('/')
    await waitFor(() => expect(document.querySelector('.animate-pulse.bg-primary-container')).not.toBeNull())
  })

  it('si el back no responde lo avisa en el footer', async () => {
    servidor.use(http.get(url('/api/tiendas'), () => HttpResponse.error()))
    renderizarEn('/')
    expect(await screen.findByText('Servidor sin respuesta')).toBeInTheDocument()
  })

  it('una ruta inexistente muestra el 404 dentro del layout', () => {
    renderizarEn('/no-existe')
    expect(screen.getByRole('heading', { name: 'Página no encontrada' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'TopDeck.gg' })).toBeInTheDocument()
  })
})

describe('panel admin', () => {
  it('sin sesión manda al login', () => {
    const { router } = renderizarEn('/admin/fechas')
    expect(router.state.location.pathname).toBe('/admin/login')
    expect(screen.getByRole('heading', { name: 'Panel Admin' })).toBeInTheDocument()
  })

  it('el login guarda la sesión y vuelve a donde se quería entrar', async () => {
    servidor.use(http.post(url('/api/auth/login'), () =>
      HttpResponse.json({ token: 't', tipo: 'Bearer', expiraEn: new Date(Date.now() + 3_600_000).toISOString() })))
    const { router } = renderizarEn('/admin/semanas')
    await userEvent.type(screen.getByLabelText('Usuario'), 'admin')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'clave')
    await userEvent.click(screen.getByRole('button', { name: /ingresar/i }))
    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/semanas'))
    expect(screen.getByRole('button', { name: /salir/i })).toBeInTheDocument()
  })

  it('credenciales incorrectas muestran el error', async () => {
    servidor.use(http.post(url('/api/auth/login'), () =>
      HttpResponse.json({ title: 'No autorizado', status: 401, detail: 'Usuario o contraseña incorrectos' }, { status: 401 })))
    renderizarEn('/admin/login')
    await userEvent.type(screen.getByLabelText('Usuario'), 'admin')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'mala')
    await userEvent.click(screen.getByRole('button', { name: /ingresar/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Usuario o contraseña incorrectos.')
  })

  it('con sesión entra al panel y "Salir" la cierra', async () => {
    guardarSesion({ token: 't', tipo: 'Bearer', expiraEn: new Date(Date.now() + 3_600_000).toISOString() })
    const { router } = renderizarEn('/admin')
    expect(router.state.location.pathname).toBe('/admin/fechas')
    await userEvent.click(screen.getByRole('button', { name: /salir/i }))
    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/login'))
  })
})
