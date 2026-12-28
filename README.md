# AvisaPago (V1 — Alertas de pagos Yape)

Sistema de alertas en tiempo real para comercios: el celular Android del **dueño (`OWNER`)** captura las notificaciones de pagos recibidos en **Yape**, las envía al backend y el **cajero (`CASHIER`)** recibe el aviso al instante con **nombre, monto y hora**.

> **Versión 1:** enfocada exclusivamente en **Yape** y en completar el flujo principal de punta a punta de forma iterativa. Plin, bancos y analítica avanzada quedan para la V2.

---

## Alcance y decisiones técnicas (V1)

| Tema | Decisión V1 |
| :--- | :--- |
| **Billetera** | Solo **Yape** (Plin y bancos en V2) |
| **Usuarios / Roles** | Dos roles: Dueño (`OWNER`) y Cajero (`CASHIER`) |
| **App móvil** | Una sola app Android en Kotlin (Jetpack Compose), con modo según el rol |
| **Backend** | Node.js + Express + TypeScript (`strict`) |
| **Base de datos** | PostgreSQL |
| **Notificaciones push** | Firebase Cloud Messaging (FCM) con prioridad alta |
| **Fuera de alcance V1** | iOS/iPhone, inteligencia de negocios, múltiples locales, registro público |

> **Nota sobre seguridad:** TypeScript previene errores de tipos en desarrollo, pero no valida datos en tiempo de ejecución. La seguridad del sistema se apoya en validar cada entrada (Zod), autenticar con contraseñas cifradas (`argon2`) + tokens de acceso cortos / refresh tokens revocables y autorizar cada endpoint por rol.

---

## Requisitos (V1)

### Funcionales
- **RF1:** El dueño inicia sesión y concede el permiso de acceso a notificaciones (`NotificationListenerService`).
- **RF2:** La app captura únicamente notificaciones de pagos recibidos provenientes del paquete oficial de Yape.
- **RF3:** Cada pago registrado muestra nombre del pagador, monto y hora.
- **RF4:** El cajero recibe el aviso en tiempo real y visualiza la lista de pagos del día.
- **RF5:** Sin conexión a internet, el pago queda en cola local y se reenvía al recuperar conexión, marcado como atrasado.
- **RF6:** El cajero ve una alerta si el celular del dueño deja de reportar su señal de actividad (*heartbeat*).

### No funcionales
- **Latencia:** `p95 <= 3 s` desde la captura en el celular del dueño hasta la pantalla del cajero (ambos en línea).
- **Confiabilidad:** ningún pago capturado se pierde ni se duplica (idempotencia por `client_id`).
- **Seguridad y privacidad:** todo el tráfico por HTTPS y almacenamiento mínimo de datos necesarios (cumplimiento de la Ley N.º 29733).
- **Eficiencia:** consumo bajo de batería.

---

## Arquitectura general

1. **Android del dueño (`OWNER`):** `NotificationListenerService` filtrado al paquete de Yape + parser aislado, cola local (Room) y envío inmediato o reintentos con `WorkManager`.
2. **API Express (TypeScript):** valida entradas (Zod), aplica idempotencia, persiste el pago y dispara el aviso.
3. **PostgreSQL:** fuente de verdad de usuarios, dispositivos, sesiones y pagos.
4. **FCM:** envía notificación de alta prioridad al dispositivo del cajero.
5. **Android del cajero (`CASHIER`):** muestra notificación con sonido, actualiza la lista y confirma recepción; sincroniza al abrir la app.

---

## Diseño de datos y API

### Tablas principales (PostgreSQL)

| Tabla | Campos principales |
| :--- | :--- |
| `users` | `id`, `username`, `password_hash`, `role` (`OWNER` \| `CASHIER`) |
| `devices` | `id`, `user_id`, `fcm_token`, `last_seen_at` |
| `refresh_tokens` | `id`, `user_id`, `token_hash`, `expires_at`, `revoked_at` |
| `payments` | `id`, `seq`, `client_id` (único), `payer_name`, `amount_cents`, `source`, `raw_text`, `captured_at`, `received_at`, `delivered_at` |

- **Montos:** se almacenan como enteros en céntimos (`amount_cents`) para evitar errores de punto flotante.
- **Idempotencia:** `client_id` se genera en el celular a partir de la clave de la notificación, su hora y su texto; si llega repetido, `POST /payments` responde con éxito sin duplicar.

### Endpoints de la API

| Método y ruta | Rol | Uso |
| :--- | :--- | :--- |
| `POST /auth/login` | Ambos | Iniciar sesión |
| `POST /auth/refresh` | Ambos | Renovar token de acceso |
| `POST /auth/logout` | Ambos | Cerrar sesión (revocar refresh token) |
| `PUT /devices/fcm-token` | Ambos | Registrar o actualizar token FCM del dispositivo |
| `POST /payments` | `OWNER` | Subir un pago capturado (idempotente) |
| `GET /payments?after=seq` | Ambos | Obtener pagos pendientes/recientes desde `seq` |
| `POST /payments/:id/delivered` | `CASHIER` | Confirmar recepción del pago en el cajero |
| `POST /heartbeat` | `OWNER` | Reportar que el dispositivo del dueño sigue activo |
| `GET /status` | Ambos | Consultar si el dueño está en línea |

---

## Estructura del repositorio y módulos

### App Android (`app/`)
- **Package / Application ID:** `com.tuempresa.avisapago`
- **Arquitectura:** MVVM con capas `data`, `domain` y `ui` (Jetpack Compose, Coroutines/Flow, Retrofit, WorkManager, almacenamiento seguro con Android Keystore / Security Crypto).
- **Pantallas V1:** inicio de sesión, explicación y estado de permisos (dueño), lista de pagos del día (dueño y cajero) y ajustes.

### Backend Node.js / TypeScript (estructura objetivo)
```text
src/
  modules/{auth,devices,payments,status}/
    routes.ts  controller.ts  service.ts  repository.ts  schema.ts
  middlewares/   # auth, autorización por rol, manejo de errores, rate limit
  config/        # app.ts, server.ts
```

---

## Plan SDLC por etapas (V1)

1. **Etapa 1 — Requisitos:** recolección de ejemplos reales de notificaciones de Yape (pagos por QR y por número, con nombres anonimizados). *Cierre:* formato exacto de cada tipo de notificación documentado.
2. **Etapa 2 — Diseño:** arquitectura, esquema SQL, contrato de API y bocetos de pantallas. *Cierre:* trazabilidad completa de un pago (normal, sin internet y duplicado).
3. **Etapa 3 — Backend:** proyecto TS `strict` + ESLint + migraciones (Prisma o Drizzle), `argon2`, JWT + refresh revocable, Zod, idempotencia en `POST /payments`, FCM, `helmet`, rate limit de login y logs sin datos personales. *Cierre:* tests pasando, cajero bloqueado para crear pagos y sin duplicados.
4. **Etapa 4 — App Android:** login con tokens cifrados, pantalla previa de permisos, `NotificationListenerService` filtrado a Yape, parser separado (lo no reconocido se marca para revisión), cola offline + `WorkManager`, FCM con sonido en cajero, sincronización al abrir y *heartbeat* periódico. *Cierre:* un pago real de Yape aparece en el celular del cajero con datos correctos.
5. **Etapa 5 — Pruebas:** validación del parser con ejemplos reales, rechazo de notificaciones falsas de otras apps, recuperación offline (marcado como atrasado), idempotencia vs. dos pagos reales seguidos del mismo monto, supervivencia tras reinicio/reposo y prueba de carga de 100 pagos (`p95 <= 3 s` ajustando desfase de relojes con `captured_at`, `received_at` y `delivered_at`). *Cierre:* 1 semana en operación real comparada contra movimientos de Yape sin pérdidas sin explicación.
6. **Etapa 6 — Despliegue:** API bajo HTTPS, BD con backups probados, entornos separados (pruebas/producción), política de privacidad (Ley 29733) y revisión de políticas de distribución (instalación directa o Google Play).
7. **Etapa 7 — Mantenimiento:** monitoreo de errores, `p95` y desconexiones del dueño; actualización del parser ante cambios en textos de Yape y revisión ante nuevas versiones de Android.

---

## Riesgos principales y mitigación

| Riesgo | Mitigación |
| :--- | :--- |
| Yape cambia el texto de sus notificaciones | Parser aislado, pruebas con ejemplos reales y alerta para mensajes no reconocidos |
| Android cierra la app en segundo plano | Desactivar restricciones de batería y monitorear el *heartbeat* |
| Retraso en entrega de FCM | Sincronización automática al abrir la app (`GET /payments?after=seq`) |
| Celular del dueño apagado o sin red | Alerta visible en el cajero (`GET /status`) para verificar por otro medio |

---

## Hoja de ruta — Versión 2

- Soporte para **Plin y bancos** (un parser dedicado por aplicación).
- Múltiples cajeros y múltiples locales.
- Reportes por día, hora y ticket promedio; identificación de clientes frecuentes.
- Exportación de movimientos a Excel.
