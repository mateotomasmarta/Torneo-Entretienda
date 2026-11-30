import { setupWorker } from 'msw/browser'
import { crearHandlers } from './handlers'

/** Arranca el back simulado en el navegador (solo con npm run dev:mock, ver main.tsx). */
export function iniciarMocks() {
  return setupWorker(...crearHandlers(400)).start({ onUnhandledFrame: 'bypass', quiet: true })
}
