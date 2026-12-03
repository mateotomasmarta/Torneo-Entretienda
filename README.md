# Torneo Entretienda Lairen

Plataforma web pública para seguir el torneo de **Lairen: La Historia** que se juega entre tres tiendas: **Magic Dealers**, **Antigua** y **Card Citadel**. Toma los resultados de cada fecha desde la API de [TopDeck.gg](https://topdeck.gg), los guarda en una base propia y arma la tabla general, las tablas de cada tienda y las estadísticas de cada jugador.

> **Principio rector:** los puntos los pone TopDeck. El sistema nunca inventa ni edita puntos: solo los guarda y les aplica las reglas del torneo.

## Índice

- [Stack](#stack)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Funcionalidades](#funcionalidades)
- [Reglas del torneo](#reglas-del-torneo)
- [Modelo de datos](#modelo-de-datos)
- [Integración con TopDeck](#integración-con-topdeck)
- [Requerimientos funcionales](#requerimientos-funcionales)
- [Requerimientos no funcionales](#requerimientos-no-funcionales)
- [API propia](#api-propia)
- [Librerías clave del back](#librerías-clave-del-back)
- [Diseño (Stitch + Tailwind)](#diseño-stitch--tailwind)
- [Variables de entorno](#variables-de-entorno)
- [Deploy](#deploy)
- [Plan de desarrollo](#plan-de-desarrollo)
- [Pendientes](#pendientes)

---

## Stack

| Capa | Tecnología | Hosting |
|---|---|---|
| Back | Java 25, Spring Boot 4 (Web, Data JPA, Security, Validation, Actuator), Lombok, JWT, Flyway, Resilience4j, springdoc-openapi | Render (Docker) |
| Front | React + Vite + Tailwind CSS | Vercel |
| Base de datos | PostgreSQL | Supabase |
| Keep-alive | cron-job.org pegándole a `/actuator/health` cada 10 min los días de fecha | — |

Desarrollo local: PostgreSQL en Docker (Docker Desktop) y tests de integración con Testcontainers.

## Estructura del repositorio

Monorepo:

```
backend/    API en Spring Boot
frontend/   App en React + Vite + TypeScript + Tailwind
design/     Exports de Stitch (una carpeta por pantalla, con code.html y screen.png) y DESIGN.md
```

### Correr el backend en local

Requisitos: Java 25 y Docker Desktop abierto. No hace falta instalar Maven (se usa el wrapper).

Antes de la primera vez: copiar `backend/.env.example` como `backend/.env` y completar al menos `JWT_SECRET` (sin él la app no arranca). `TOPDECK_API_KEY` y los admins son necesarios para cargar fechas y entrar al panel.

```bash
cd backend
./mvnw spring-boot:run   # levanta Postgres (compose.yaml) y la API en :8080
./mvnw verify            # tests (Testcontainers crea un Postgres descartable)
```

- Health: http://localhost:8080/actuator/health
- Swagger: http://localhost:8080/swagger-ui.html, solo con `SWAGGER_HABILITADO=true` en `backend/.env` (está apagado por defecto para que no quede público en producción). Para los endpoints de admin: hacer login en `POST /api/auth/login`, copiar el `token` y pegarlo en **Authorize**.

### Correr el frontend en local

Requisitos: Node 24. El front le pega al back en `VITE_API_URL` (por defecto `http://localhost:8080`); para cambiarla, copiar `frontend/.env.example` como `frontend/.env.local`.

```bash
cd frontend
npm install
npm run dev     # http://localhost:5173 (el origen que el back permite por CORS)
npm run dev:mock  # igual, pero con datos de ejemplo (src/mocks) en lugar del back
npm test        # tests con Vitest; el back se simula con MSW
npm run lint    # oxlint
npm run build   # chequeo de tipos + build de producción en dist/
```

Estructura de `frontend/src`:

| Carpeta | Qué tiene |
|---|---|
| `api/` | `tipos.ts` (espejo de los DTO del back), `cliente.ts` (`fetch` + errores ProblemDetail), `endpoints.ts` (una función por endpoint), `consultas.ts` (hooks de TanStack Query) y la sesión del admin |
| `layout/` | Header, barra inferior mobile, footer con la atribución a TopDeck, layout del panel admin |
| `ui/` | Piezas comunes: íconos, chips de tienda, estados de carga/error/vacío |
| `paginas/` | Una pantalla por ruta (ver `rutas.tsx`) |

---

## Funcionalidades

### Público (sin login)

- **Tabla general:** suma de todas las semanas, aplicando el descarte semanal.
- **Tabla de cada tienda:** con las reglas propias de cada tienda.
- **Tabla de cada fecha:** el standing de TopDeck tal cual. Si la fecha está en curso, se ve en vivo y se marca como provisoria.
- **Perfil de jugador:**
  - Puntos totales y puntos repartidos por tienda.
  - Promedio de puntos de oponente.
  - Historial de fechas, con las descartadas marcadas.
  - Enfrentamientos, filtrables por tienda y/o por fecha.
- **Cara a cara:** historial entre dos jugadores.

### Admin (con login)

Hay solo 2 usuarios admin. No hay registro ni cuentas de jugadores.

- Cargar una fecha pegando el link o el TID de TopDeck y eligiendo tienda y semana.
- Re-sincronizar o borrar una fecha.
- Unir dos registros de jugador que son la misma persona.

---

## Reglas del torneo

### Conceptos

- **Fecha:** un torneo de TopDeck jugado en una tienda.
- **Semana:** grupo de 3 fechas, una por tienda (por ejemplo: lunes Dealers, martes Antigua, viernes Citadel). El admin asigna la semana al cargar la fecha.
- **Puntos de una fecha:** los que figuran en el standing de TopDeck para ese jugador.
- **Ausencia:** si un jugador no aparece en el standing de una fecha, cuenta como ausencia y vale 0 puntos. Esto incluye a los jugadores que TopDeck omite por no llegar al mínimo de partidas (ver RES-07).
- **Fecha no jugada:** si una tienda no hace su fecha en una semana, esa fecha vale 0 para todos en la tabla general. En la tabla de esa tienda no cuenta: solo entran las fechas que se jugaron.

### Tabla general

- Mientras la semana está abierta, se suman las fechas cargadas sin descarte. Es provisorio.
- La fecha en curso también entra en la general, con sus resultados provisorios: la general se mueve en vivo. (Las tablas por tienda, en cambio, solo usan fechas terminadas.)
- La semana se cierra cuando sus 3 fechas están terminadas (con su sincronización final), o marcadas como no jugadas.
- Al cerrar la semana, a cada jugador se le descarta su fecha con menos puntos. Si faltó a alguna, la ausencia (0) es la que se descarta.
- El total del jugador es la suma de todas sus semanas, con sus descartes.

Ejemplo, semana 1:

| Jugador | Antigua | Dealers | Citadel | Se descarta | Total semana |
|---|---|---|---|---|---|
| Mateo | 10 | 15 | 15 | Antigua (10) | 30 |
| Carlos | 12 | 10 | 9 | Citadel (9) | 22 |

Desempate de la tabla general, en este orden:

1. **Promedio de oponente:** el promedio del dato de oponente que da TopDeck en cada fecha, calculado solo sobre las fechas que cuentan para ese jugador. Las ausencias no tienen dato, y la fecha descartada se excluye por completo. Quien no tiene ningún dato queda último entre los empatados.
2. **Cara a cara:** gana el que más veces le ganó al otro. Si hay 3 o más empatados, es una mini-liga: gana el que más victorias tiene contra los otros empatados. Los empates y los byes no suman.
3. **Mejor puesto:** gana quien tenga el mejor puesto individual en una fecha que cuente; si coincide, se compara el segundo mejor, y así.
4. **Si sigue igual:** comparten la posición (1, 2, 2, 4) y se listan en orden alfabético.

Las tablas de cada tienda usan los mismos desempates, con los partidos de esa tienda.

### Tablas por tienda

Cada tienda tiene su propia regla, implementada con el patrón **Strategy**: una interfaz `ReglaTienda` con una implementación por tienda. En todas, las ausencias valen 0. Cada tabla acumula todas las fechas terminadas de esa tienda (no se agrupa por semana); si hay una fecha en curso de esa tienda, la tabla se muestra con un aviso de "provisorio".

| Tienda | Regla |
|---|---|
| Magic Dealers | Puntos de cada fecha +1 por asistencia. Se descarta la peor fecha (la de menos puntos, contando el +1). |
| Antigua | Se descartan las 2 peores fechas. |
| Card Citadel | Se suman todas las fechas, sin descarte. |

- El descarte de Dealers y de Antigua es dinámico: la tabla siempre muestra el resultado como si el torneo terminara hoy.
- **Siempre cuenta al menos una fecha:** se descartan como máximo `fechas de la tienda − 1`. Antigua con 1 fecha cuenta esa; con 2 o 3 cuenta la mejor; con 4 las 2 mejores. Así los totales nunca bajan cuando se juega una fecha nueva.
- El +1 de asistencia de Dealers aplica solo a la tabla de Dealers, no a la general.
- Si dos fechas empatan como la peor, se tacha la **más antigua**. A igual puntaje, una ausencia se descarta antes que una fecha jugada.

#### Algoritmo (igual para las tres)

Para cada jugador que jugó al menos una fecha en esa tienda:

1. Se arma su lista de puntos con todas las fechas terminadas de la tienda, en orden. Si no aparece en el standing de una fecha, vale 0 (ausencia).
2. Si la tienda da punto por asistencia, se suma +1 a cada fecha jugada. Las ausencias quedan en 0.
3. Se ordena la lista de menor a mayor y se sacan las N peores según la tienda (Dealers 1, Antigua 2, Citadel 0), sin dejar nunca menos de una fecha. Las ausencias (0) siempre salen primero.
4. El total es la suma de lo que queda.
5. Se ordena la tabla por total, de mayor a menor, con los desempates de la tabla general.

Columnas de la tabla: posición, jugador, fechas jugadas y puntos totales. En el perfil del jugador, las fechas descartadas de cada tienda se muestran tachadas.

#### Ejemplos (4 fechas por tienda)

**Magic Dealers** (+1 por asistencia, se descarta 1):

| Jugador | F1 | F2 | F3 | F4 | Con +1 | Se descarta | Total |
|---|---|---|---|---|---|---|---|
| Mateo | 15 | 12 | ausente | 9 | 16, 13, 0, 10 | 0 (ausencia) | 39 |
| Carlos | 10 | 8 | 14 | 11 | 11, 9, 15, 12 | 9 | 38 |

**Antigua** (se descartan 2):

| Jugador | F1 | F2 | F3 | F4 | Se descartan | Total |
|---|---|---|---|---|---|---|
| Mateo | 10 | 14 | 6 | 12 | 6 y 10 | 26 |
| Carlos | 12 | ausente | 9 | 15 | 0 (ausencia) y 9 | 27 |

**Card Citadel** (sin descarte):

| Jugador | F1 | F2 | F3 | F4 | Total |
|---|---|---|---|---|---|
| Mateo | 15 | 9 | 12 | ausente | 36 |
| Carlos | 9 | 13 | 10 | 11 | 43 |

Estos ejemplos se usan como tests unitarios de cada regla.

#### Implementación: patrón Strategy

```java
public interface ReglaTienda {
    int puntosPorAsistencia();   // Dealers: 1, el resto: 0
    int fechasADescartar();      // Dealers: 1, Antigua: 2, Citadel: 0

    // puntos: una posición por fecha terminada de la tienda; null = ausencia
    default int calcularTotal(List<Integer> puntos) {
        return puntos.stream()
            .map(p -> p == null ? 0 : p + puntosPorAsistencia())
            .sorted()
            .skip(fechasADescartar())
            .mapToInt(Integer::intValue)
            .sum();
    }
}
```

- Una clase por tienda: `DealersRegla`, `AntiguaRegla` y `CitadelRegla`.
- `Tienda.regla` (enum) indica qué estrategia usar. Un `Map<ReglaEnum, ReglaTienda>` inyectado por Spring devuelve la implementación correcta.
- Agregar una tienda nueva es agregar una clase, sin tocar el resto.
- La tabla general usa la misma idea, pero por semana y descartando 1 por semana.

### Cálculo

Las tablas no se guardan: se calculan a partir de los resultados guardados cada vez que se consultan. Así, si se re-sincroniza o se borra una fecha, todo se recalcula solo.

---

## Modelo de datos

```
Tienda          id, nombre, regla (DEALERS | ANTIGUA | CITADEL)
Semana          id, numero, noJugadas (tiendas sin fecha esa semana)
Fecha           id, tid, tienda, semana, dia, estado (PROXIMA | EN_CURSO | TERMINADA),
                definitiva, cargadaPor, ultimaSincronizacion
Jugador         id, topdeckId, nombre, unidoA (nullable, para el merge)
ResultadoFecha  id, fecha, jugador, posicion, puntos, datoOponente, provisorio
Partido         id, fecha, ronda, jugadorA, jugadorB, ganador (nullable = empate), provisorio
Usuario         id, username, passwordHash
```

- `ResultadoFecha` sale de `/standings` y es la base de todas las tablas.
- `Partido` sale de `/rounds` y alimenta el historial y los cara a cara. Incluye los partidos de jugadores omitidos del standing.
- Un jugador con `unidoA` se trata como el jugador destino en todos los cálculos.

---

## Integración con TopDeck

Documentación oficial: https://topdeck.gg/docs/tournaments-v2

### Restricciones

- **RES-01 – Atribución obligatoria.** Toda pantalla que muestre datos de TopDeck tiene que tener un crédito visible con link a TopDeck.gg, por ejemplo "Data provided by TopDeck.gg" en el footer.
- **RES-02 – Autenticación.** Cada request lleva la API key en el header `Authorization`, más `Content-Type: application/json`. Base URL: `https://topdeck.gg/api`.
- **RES-03 – Límite por minuto** (por API key):
  - 50/min para `GET /v2/tournaments/{TID}`, `/standings`, `/players/{ID}` y `/rounds`.
  - 5/min para `POST /v2/tournaments` y `POST /v2/tournaments/create`.
  - 100/min para el resto.
  - Si se supera, la API responde HTTP 429.
- **RES-04 – Límite diario.** 1.000.000 documentos leídos por día (UTC) por cuenta. Cuando se agota, los endpoints de 5/min devuelven 429 hasta la medianoche UTC.
- **RES-05 – Nombre del juego.** Se usa exactamente `"Lairen: La Historia"`, con el formato vacío (`""`). En `GET /v2/tournaments`, el juego y el formato distinguen mayúsculas y minúsculas.
- **RES-06 – Torneos en curso.** Se pueden consultar standings y rondas, pero las decklists quedan ocultas hasta que termina el evento, salvo que el organizador active "Show Decks".
- **RES-07 – Jugadores omitidos.** Los jugadores que no llegan al mínimo de partidas del evento no aparecen en `/standings`.
- **RES-08 – Endpoints restringidos.** No usar `/attendees`, `/register` ni los endpoints de clock: requieren rol de staff en el torneo. `POST /v2/tournaments` solo sirve para torneos terminados.

> Los límites y nombres de RES-03 a RES-05 salen de la documentación oficial. Pueden cambiar: revisarlos antes de cada entrega.

### Formato real verificado (T3, torneo `mini-liga-2-fecha-4`)

- **TID:** es el slug del link: `https://topdeck.gg/event/{TID}`.
- **Endpoints usados:** `GET /v2/tournaments/{TID}/info` (estado) y `GET /v2/tournaments/{TID}` (datos, standings y rondas en una sola llamada).
- **Estado** (`/info` → `status`): `"Not Started"`, `"Ongoing"` o `"Complete"`.
- **Standings:** `standing` (posición), `id` (jugador), `name`, `points` (entero, 3 por victoria) y `opponentWinRate` (0 a 1, sin redondear: se guarda con 10 decimales).
- **Rondas:** `round` es un número en las suizas o un texto en los playoffs (`"Top 8"`, `"Finals"`). Cada mesa trae `players[{id, name}]`, `winner_id` (id del ganador, `"Draw"` si fue empate o `null` si no terminó) y `status` (`"Completed"`, `"Active"` o `"Bye"`; la mesa de byes tiene `table: "Byes"`).
- **Prueba manual contra la API real:** `./mvnw test -Dtest=TopDeckRealTest -Dtopdeck.real=true` (necesita `TOPDECK_API_KEY` en `backend/.env`).

---

## Requerimientos funcionales

- **RF-01 – Alta de fecha por link.** El admin pega el link de TopDeck (o el TID solo) y elige tienda y número de semana. El sistema extrae el TID. Si la semana no existe, se crea en el momento. Si el torneo ya empezó o terminó, se sincroniza en el mismo alta.
- **RF-02 – Validación al dar de alta.** Antes de guardar, el sistema consulta `/info` y verifica que el torneo exista, que sea de Lairen y que el TID no esté cargado.
- **RF-03 – Estado de la fecha.** Cada fecha guarda su estado (próxima, en curso o terminada) según `/info`.
- **RF-04 – Resultados provisorios.** Mientras la fecha está en curso, cada sincronización reemplaza los resultados provisorios de esa fecha, sin acumularlos.
- **RF-05 – Cierre de fecha.** Cuando la fecha termina, se hace una última sincronización y los resultados quedan como definitivos. Si con eso se completan las 3 fechas de la semana, la semana se cierra y se aplica el descarte.
- **RF-06 – Identidad del jugador.** Los jugadores se unen entre fechas por su ID de TopDeck. El admin puede unir manualmente dos registros que sean la misma persona.
- **RF-07 – Re-sincronización manual.** El admin puede volver a sincronizar o borrar una fecha si hubo correcciones en TopDeck.
- **RF-08 – Vistas.** Una vista "fecha en vivo" (provisoria, se actualiza por ronda), una tabla por tienda y una tabla general que suma las semanas.
- **RF-09 – Fecha no jugada.** El admin puede marcar que una tienda no hizo su fecha en una semana. Esa fecha vale 0 para todos.

## Requerimientos no funcionales

- **RNF-01 – Seguridad de la key.** La API key de TopDeck se guarda en una variable de entorno del back. Nunca se expone al front ni se sube al repositorio.
- **RNF-02 – Independencia de TopDeck.** El front consume solo el back propio. Los datos se guardan en la base local, así la app sigue funcionando aunque TopDeck esté caído o devuelva 429.
- **RNF-03 – Frecuencia de sincronización.** Solo se consultan las fechas en curso, como máximo cada 1–2 minutos (configurado en 60 s, `torneo.sync.intervalo`). Las fechas terminadas no se vuelven a consultar, salvo una re-sincronización manual. Excepciones: una fecha próxima se consulta (solo `/info`) desde 1 hora antes de su inicio, para detectar cuándo arranca; y una terminada a la que le falló la sincronización final se reintenta.
- **RNF-04 – Manejo de errores.** Ante un 429 se reintenta con espera creciente (backoff), usando `@Retry` de Resilience4j, y un `RateLimiter` mantiene las llamadas por debajo del límite de RES-03. Ante un 404, el link se informa como inválido. Cualquier error se registra en el log sin cortar el resto de la sincronización.
- **RNF-05 – Seguridad del admin.** Contraseñas hasheadas con BCrypt. Los usuarios admin se crean al arrancar, con las credenciales leídas de variables de entorno. Rutas `/api/admin/**` protegidas con JWT (header `Authorization: Bearer ...`, vence a las 12 h); el resto de los GET son públicos. El login acepta como máximo 10 intentos por minuto (después responde 429).

---

## API propia

### Pública

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/tiendas` | Las tiendas, con el día en que juegan y su dirección |
| GET | `/api/tablas/general` | Tabla general con descartes y desempates (incluye la fecha en curso, marcada como provisoria) |
| GET | `/api/tablas/tiendas/{tiendaId}` | Tabla de una tienda con su regla |
| GET | `/api/fechas?tienda=&semana=&estado=` | Listado de fechas, la más reciente primero (`estado=EN_CURSO` para las fechas en vivo) |
| GET | `/api/fechas/{id}` | Standing de TopDeck con el récord de cada jugador, las rondas con sus mesas (en vivo si está en curso) y los premios por puesto |
| GET | `/api/fechas/{id}/inscriptos` | Inscriptos a una fecha próxima según TopDeck (se guarda un minuto) |
| GET | `/api/jugadores?buscar=` | Buscador por nombre, sin importar mayúsculas ni acentos (máximo 20) |
| GET | `/api/jugadores/{id}` | Perfil: posición y total general, promedio de oponente, récord y % de victorias, puntos por tienda (brutos y en cada tabla) e historial con las fechas descartadas |
| GET | `/api/jugadores/{id}/partidos?tienda=&fecha=` | Enfrentamientos filtrados, con rival, mesa y games |
| GET | `/api/jugadores/{id}/vs/{rivalId}` | Cara a cara |

- Las cuentas unidas (merge) se muestran siempre como su jugador principal. El perfil de una cuenta unida devuelve el del principal (con su `id`).
- El récord cuenta victorias, derrotas y empates; los byes van aparte y los partidos en juego no cuentan.

### Admin (JWT)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Devuelve el JWT, el rol (`ADMIN` o `TIENDA`) y la tienda del usuario (`{username, password}`). 429 si hubo demasiados intentos desde esa IP o contra ese usuario |
| POST | `/api/auth/logout` | Anula el token con el que se llama (botón "Salir"); las otras sesiones del mismo usuario siguen abiertas |
| POST | `/api/admin/semanas` | Crea una semana (`{numero}`) |
| DELETE | `/api/admin/semanas/{numero}` | Borra una semana, solo si está vacía |
| POST | `/api/admin/semanas/{numero}/no-jugada` | Marca la fecha de una tienda como no jugada (`{tiendaId}`) |
| POST | `/api/admin/fechas` | Alta de fecha por link o TID (`{link, tiendaId, semana}`) |
| POST | `/api/admin/fechas/{id}/sync` | Re-sincroniza una fecha |
| DELETE | `/api/admin/fechas/{id}` | Borra una fecha y sus resultados |
| POST | `/api/admin/fechas/{id}/premios` | Premios por puesto, en texto libre (`{premios: [{posicion, descripcion}]}`); reemplaza los anteriores |
| POST | `/api/admin/jugadores/merge` | Une dos jugadores (`{origenId, destinoId}`); siempre al principal final |
| GET | `/api/admin/jugadores/unidos` | Cuentas unidas a otra, con su principal (para poder separarlas) |
| POST | `/api/admin/jugadores/{id}/separar` | Deshace una unión |
| GET | `/api/admin/usuarios` | Usuarios de tienda |
| POST | `/api/admin/usuarios` | Crea un usuario de tienda (`{username, password, tiendaId}`) |
| POST | `/api/admin/usuarios/{id}/clave` | Cambia su contraseña (`{password}`) |
| DELETE | `/api/admin/usuarios/{id}` | Borra un usuario de tienda (sus fechas quedan) |

Las semanas se identifican por su **número** (el que ve el admin), no por id.

**Sesiones.** El token dura 8 horas (`JWT_DURACION`) y en cada pedido se verifica contra la base: deja de valer si se hace "Salir", si se le cambia la contraseña al usuario (o al admin en sus variables), si se lo borra, o si un admin sale de las variables de entorno. En esos casos el pedido da 401 y el front vuelve al login.

**Límites.** Login: 10 intentos por minuto por IP, 10 fallos cada 15 minutos por usuario (desde cualquier IP) y 100 por minuto en total. Resto de la API: 300 pedidos por minuto por IP. Pasado el límite, 429 con `Retry-After`. Se configuran en `seguridad.limites` de `application.yml`.

### Panel de tienda (JWT de un usuario de tienda)

Lo mismo que el admin con las fechas, pero solo las de su tienda. Con la semana cerrada ya no puede borrar su fecha (403): eso lo hace el admin.

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/tienda` | Su tienda |
| GET | `/api/tienda/fechas` | Sus fechas, la más reciente primero |
| POST | `/api/tienda/fechas` | Alta de fecha de su tienda (`{link, semana}`) |
| POST | `/api/tienda/fechas/{id}/sync` | Re-sincroniza una de sus fechas |
| DELETE | `/api/tienda/fechas/{id}` | Borra una de sus fechas, si su semana no cerró |
| POST | `/api/tienda/fechas/{id}/premios` | Premios por puesto de una de sus fechas (se pueden cambiar siempre) |
| POST | `/api/tienda/semanas/{numero}/no-jugada` | Marca su fecha de esa semana como no jugada |
| GET | `/api/tienda/estadisticas` | Asistencia por fecha, jugadores nuevos y habituales |

### Errores

Todos los errores usan el formato estándar **ProblemDetail** (RFC 9457, `application/problem+json`):

```json
{ "type": "about:blank", "title": "Dato inválido", "status": 400, "detail": "La semana 3 ya existe", "instance": "/api/admin/semanas" }
```

| Código | Cuándo |
|---|---|
| 400 | Dato inválido (con `errores` por campo si falla la validación) o link de TopDeck inválido |
| 401 | Falta el token, es inválido o venció; o usuario/contraseña incorrectos en el login |
| 403 | El token no tiene permiso |
| 404 | No existe lo pedido (fecha, semana, tienda, jugador) |
| 409 | Choque con datos existentes (por ejemplo, la misma fecha cargada dos veces a la vez) |
| 429 | Demasiados intentos de login |
| 503 | TopDeck no responde (después de los reintentos) |
| 500 | Error inesperado (sin detalles; el detalle queda en el log) |

## Librerías clave del back

| Librería | Para qué | Cómo se usa |
|---|---|---|
| Flyway | Versionar el esquema de la base | Scripts en `src/main/resources/db/migration` (`V1__init.sql`, `V2__...sql`). Nunca se edita una migración ya aplicada: cada cambio es un script nuevo. Hibernate queda en `spring.jpa.hibernate.ddl-auto=validate`. |
| Resilience4j | Llamadas a TopDeck que no se caen ni pasan los límites | `@Retry` con backoff exponencial ante 429 y errores de red. `@RateLimiter` configurado por debajo de 50 requests por minuto. Un 404 no se reintenta. Configuración en `application.yml`. |
| springdoc-openapi | Documentación automática de la API | Swagger UI en `/swagger-ui.html`. Endpoints de admin marcados con el esquema de seguridad JWT. Apagado por defecto (`SWAGGER_HABILITADO`): en producción mostraría el mapa de los endpoints de admin. |

---

## Diseño (Stitch + Tailwind)

Los mockups se hacen en Google Stitch. Stitch exporta cada pantalla como HTML + Tailwind CSS, que se usa como referencia visual para armar los componentes de React. No se copia tal cual al proyecto.

### Estilo

Tema medieval minimalista:

- Fondo casi negro, acentos en naranja fuego y dorado.
- Fuego o brasas solo en el banner en vivo y en los títulos.
- Serif medieval en los títulos y sans-serif en el resto.
- Colores por tienda: Magic Dealers (azul acero), Antigua (verde musgo), Card Citadel (violeta oscuro).

### Pantallas

1. Inicio con tabla general y pestañas por tienda
2. Tabla de tienda
3. En vivo
4. Buscador de jugadores
5. Perfil de jugador
6. Cara a cara
7. Panel admin

En todas las pantallas públicas hay un header con buscador, una barra inferior (Inicio, En vivo, Fechas, Buscar) y el footer de atribución a TopDeck.

### Exportar desde Stitch

1. En el canvas de Stitch, seleccionar una pantalla y tocar el ícono de código (`< >`).
2. Descargar o copiar el HTML.
3. Guardarlo en `design/stitch/` con un nombre claro, por ejemplo `01-inicio.html` o `05-perfil.html`. Repetir con cada pantalla.
4. Guardar también una captura de cada pantalla en `design/stitch/` (`01-inicio.png`, etc.).
5. Si Stitch ofrece el `DESIGN.md`, guardarlo en `design/DESIGN.md`.

> El export en zip a veces trae solo el `DESIGN.md` y una captura, sin el HTML. Si pasa, usar el ícono de código de cada pantalla.

### Pasar el tema a Tailwind

En el `<head>` del HTML exportado, Stitch suele incluir la configuración de Tailwind (`tailwind.config = { ... }`) con los colores, las fuentes y los bordes del diseño.

- Copiar esos valores al tema del proyecto. Con Tailwind v4 van en `src/index.css`, dentro de `@theme`. Por ejemplo: `--color-fuego`, `--color-dorado`, `--color-dealers`, `--color-antigua` y `--color-citadel`.
- Las fuentes del `<link>` de Google Fonts van en `index.html`.
- No usar el CDN de Tailwind que trae el HTML exportado: el proyecto instala Tailwind con su plugin de Vite.

### Instrucción para Claude Code

> Usá los archivos de `design/stitch/` como referencia visual. Extraé el tema de Tailwind (colores, fuentes, bordes) al `@theme` de `src/index.css` y armá componentes de React reutilizables (`Header`, `Buscador`, `BarraInferior`, `TablaRanking`, `TarjetaEnVivo`, `Footer`). No copies el HTML tal cual.

---

## Variables de entorno

### Back

| Variable | Uso |
|---|---|
| `SPRING_DATASOURCE_URL` | URL JDBC del Session Pooler de Supabase (`jdbc:postgresql://...pooler.supabase.com:5432/postgres`). Obligatoria en producción: el jar no incluye el Postgres de Docker Compose de desarrollo. La app usa como máximo 5 conexiones |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base |
| `TOPDECK_API_KEY` | API key de TopDeck |
| `JWT_SECRET` | Clave para firmar los tokens (HS256). Obligatoria, mínimo 32 caracteres: sin ella la app no arranca |
| `ADMIN1_USER` / `ADMIN1_PASS` | Primer admin. Se crea al arrancar; si cambia la contraseña, se actualiza en el próximo arranque (y se cortan sus sesiones abiertas). Conviene una contraseña de 12 caracteres o más: si es más corta, el arranque lo avisa en el log |
| `ADMIN2_USER` / `ADMIN2_PASS` | Segundo admin (opcional: si faltan las variables, se saltea) |
| `FRONT_URL` | Dominio(s) del front permitidos por CORS, separados por coma (por ejemplo `https://torneo-lairen.vercel.app`). Por defecto `http://localhost:5173` (Vite en desarrollo) |
| `JWT_DURACION` | Cuánto dura un token (opcional, por defecto `8h`) |
| `SWAGGER_HABILITADO` | `true` para tener Swagger (opcional, por defecto apagado; dejarlo apagado en producción) |
| `SPRING_FLYWAY_USER` / `SPRING_FLYWAY_PASSWORD` | Opcionales: usuario con permisos de crear tablas, solo para las migraciones (ver "Usuario de la base" en Deploy). Si faltan, Flyway usa el de la app |
| `PORT` | Lo asigna Render (`server.port=${PORT:8080}`) |
| `JAVA_TOOL_OPTIONS` | Por ejemplo `-Xmx300m`, para entrar en la RAM del free tier |

### Front

| Variable | Uso |
|---|---|
| `VITE_API_URL` | URL del back |

---

## Deploy

- **Base:** crear el proyecto en Supabase y copiar la cadena del **Session Pooler** (Connect → Session pooler), no la conexión directa: la directa usa IPv6 y Render necesita IPv4. Las tablas las crea Flyway al arrancar el back; Supabase se usa solo como Postgres (sin su Auth ni su API).
- **Back:** [`backend/Dockerfile`](backend/Dockerfile) multi-stage (build con Maven y runtime con `eclipse-temurin:25-jre`, usuario sin privilegios). Crear un Web Service en Render desde el repo, con raíz `backend/` y runtime Docker, health check en `/actuator/health`, y cargar las variables de entorno (ver arriba).
  - **Memoria:** Java usa hasta el 70 % del contenedor (`-XX:MaxRAMPercentage=70`; unos 360 MB en Render free). Se puede pisar con `JAVA_TOOL_OPTIONS`.
  - **Arranque en frío:** la imagen trae una caché AOT de Java 25, entrenada al construirla. Con 512 MB y medio CPU, el arranque baja de unos 70 s a unos 37 s. Requisitos (ya están en el `ENTRYPOINT`): SerialGC, igual que en el entrenamiento, y `-Xms64m`.
  - **Probar la imagen en local:**
    ```bash
    cd backend
    docker build -t torneo-backend .
    docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:<puerto>/torneo \
      -e SPRING_DATASOURCE_USERNAME=torneo -e SPRING_DATASOURCE_PASSWORD=torneo -e JWT_SECRET=<32+ caracteres> torneo-backend
    ```
- **CI:** [GitHub Actions](.github/workflows/backend.yml) corre `./mvnw verify` (con Testcontainers) y construye la imagen en cada push y PR que toque `backend/`. No publica la imagen: Render la construye desde el repo.
- **Front:** importar el repo en Vercel (raíz `frontend/`) y cargar `VITE_API_URL`. [`frontend/vercel.json`](frontend/vercel.json) agrega los headers de seguridad (CSP, `X-Frame-Options`, etc.). **Si cambia la URL del back, hay que actualizarla también en el `connect-src` de la CSP**: si no, el navegador bloquea los pedidos a la API.
- **Usuario de la base:** la cadena del Session Pooler trae el rol `postgres`, dueño de todo. Es más seguro que la app use un rol que solo pueda leer y escribir datos, y que las migraciones usen otro. En el SQL Editor de Supabase (una vez):
  ```sql
  CREATE ROLE torneo_app LOGIN PASSWORD '<clave larga y aleatoria>';
  GRANT USAGE ON SCHEMA public TO torneo_app;
  GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO torneo_app;
  GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO torneo_app;
  -- para las tablas que creen las migraciones futuras (las corre postgres)
  ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
      GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO torneo_app;
  ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
      GRANT USAGE, SELECT ON SEQUENCES TO torneo_app;
  -- si las tablas tienen RLS activado (Supabase lo activa solo en proyectos nuevos), sin una política
  -- torneo_app no vería ninguna fila. Revisar con:
  --   SELECT relname, relrowsecurity FROM pg_class WHERE relnamespace = 'public'::regnamespace AND relkind = 'r';
  -- y, para cada tabla con relrowsecurity = true:
  --   CREATE POLICY app_todo ON <tabla> TO torneo_app USING (true) WITH CHECK (true);
  ```
  Después, en Render: `SPRING_DATASOURCE_USERNAME=torneo_app.<ref del proyecto>` y su contraseña (el pooler pide el usuario con el ref del proyecto, igual que el de `postgres`), y `SPRING_FLYWAY_USER` / `SPRING_FLYWAY_PASSWORD` con el usuario `postgres.<ref>` de antes, para que las migraciones puedan crear tablas.
- **Keep-alive:** cron-job.org pegándole a `https://<back>.onrender.com/actuator/health` cada 10 minutos, activo solo los días de fecha.

> El free tier de Render apaga el servicio tras 15 minutos sin tráfico y tiene 750 horas por mes por workspace. Como los datos quedan en la base, si el back se duerme solo tarda un poco la primera carga.

---

## Plan de desarrollo

1. **Setup:** proyecto Spring, conexión a Postgres, migración inicial de Flyway (`V1__init.sql`), entidades, repositorios y Swagger.
2. **Cliente TopDeck:** RestClient con API key, Resilience4j (retry con backoff ante 429 y rate limiter), y prueba contra un torneo real de Lairen para confirmar los campos.
3. **Alta y sincronización de fechas:** RF-01 a RF-05, con un `@Scheduled` para las fechas en curso.
4. **Reglas:** Strategy por tienda, tabla general con descarte semanal y desempates. Con tests unitarios usando el ejemplo de este README.
5. **Seguridad:** admins, login y JWT.
6. **Endpoints públicos:** tablas, fechas, jugadores y cara a cara.
7. **Front:** React + Vite + Tailwind. Tema extraído de los exports de Stitch (`design/stitch/`): tablas, fecha en vivo, buscador, perfil de jugador, cara a cara, panel admin y footer con atribución.
8. **Deploy y CI:** Docker, Render, Vercel y GitHub Actions corriendo los tests en cada push.

---

## Pendientes

- [x] Confirmar con un torneo real qué campo de `/standings` trae los puntos y cuál el dato de oponente: `points` y `opponentWinRate` (0 a 1).
- [x] Confirmar que el endpoint `/info` existe con ese nombre (RF-02, RF-03): existe, `GET /v2/tournaments/{TID}/info`.
- [x] Definir el desempate de las tablas por tienda: los mismos que la tabla general.
- [x] Definir si el descarte de Dealers y Antigua aplica desde la primera fecha: se descartan como máximo `fechas − 1`, así siempre cuenta al menos una.
