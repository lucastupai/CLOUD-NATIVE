# VidaSalud — Correcciones de Arquitectura RabbitMQ + Integración Apache Kafka

## 1. Correcciones aplicadas sobre la entrega anterior (RabbitMQ)

### 1.1 Eliminación de duplicidad de eventos
- **Causa raíz anterior:** `AppointmentEventPublisher` publicaba cada evento simultáneamente a `cmd.direct` y a `cmd.topic`, mientras `RabbitConfig` enlazaba **ambos exchanges** a las mismas colas (`q.cmd.email`, `q.cmd.admission`, `q.cmd.record`). Cada acción generaba **2 mensajes** idénticos en la misma cola.
- **Solución implementada:**
  - `cmd.direct` enruta exclusivamente comandos puntuales a `q.cmd.email` (`email.send`), `q.cmd.admission` (`admission.ticket`) y `q.cmd.record` (`record.gen`).
  - `cmd.topic` enruta eventos de ciclo de vida (`appointment.#`) a una cola independiente de auditoría (`q.evt.appointments.audit`), sin duplicar mensajes en las colas de comando.
  - Se añadieron los argumentos `x-dead-letter-exchange` (`cmd.dead.dlx`) y `x-dead-letter-routing-key` en todas las colas principales.
  - Se incorporó `IdempotencyGuard` en `ms-vidasalud-notifications` para descartar cualquier entrega repetida por `eventId`.

### 1.2 Separación limpia de capas (Dominio vs Mensajería)
- **`ms-vidasalud-appointments`:**
  - `AppointmentService` solo gestiona reglas de negocio y persistencia JPA, emitiendo eventos de dominio puros (`AppointmentCreatedEvent`, `AppointmentStatusChangedEvent`) vía `ApplicationEventPublisher`.
  - `AppointmentNotificationMapper` traduce transiciones de dominio a `NotificationCommand` sin depender de RabbitMQ ni Kafka.
  - `RabbitAppointmentEventListener` y `KafkaAppointmentEventListener` operan con `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)` en la capa de infraestructura.
- **`ms-vidasalud-notifications`:**
  - `RabbitPayloadParser` y `RabbitConsumerSupport` deserializan, validan y manejan `simulateFailure`, ACK manual y envío a DLQ en la capa de mensajería.
  - Los servicios (`EmailNotificationService`, `AdmissionTicketService`, `RecordGenerationService`, `AuditTrailService`) reciben únicamente DTOs de dominio tipados (sin `JsonNode` ni clases AMQP).
- **`ms-vidasalud-rabbit-admin` y configuración Entra ID:**
  - `AdminKeyFilter` valida `X-Admin-Key` uniformemente en todos los endpoints administrativos y `application.yml` define valor por defecto local seguro.
  - Se unificó `ENTRA_API_CLIENT_ID` (`2590960d-413c-42a8-a1c7-fc1289f4fb44`) entre `environment.ts`, `application.yml` y `compose*.yml`.

---

## 2. Arquitectura Apache Kafka (Streaming y Analítica)

Kafka complementa a RabbitMQ sin interferir en las colas de comandos operacionales:

| Tópico | Particiones | Replicación | Retención | Cleanup | Productores | Consumer Groups |
|---|---|---|---|---|---|---|
| `vidasalud.appointments.events` | 3 | 3 (`min.insync.replicas=2`) | 7 días (`604800000` ms) | `delete` | `ms-vidasalud-appointments` | `cg-vidasalud-analytics-appointments` (`ms-vidasalud-analytics`), `cg-vidasalud-audit-trail` (`ms-vidasalud-notifications`) |
| `vidasalud.analytics.metrics` | 3 | 3 (`min.insync.replicas=2`) | 30 días (`2592000000` ms) | `delete` | `ms-vidasalud-appointments`, `ms-vidasalud-catalog` | `cg-vidasalud-analytics-metrics` (`ms-vidasalud-analytics`) |
| `*.dlt` | 3 | 3 | 14 días (`1209600000` ms) | `delete` | `DeadLetterPublishingRecoverer` | `cg-vidasalud-analytics-dlt` (`autoStartup=false`) |

### Puertos del ecosistema completo
- **Frontend Angular:** `4200`
- **BFF (Spring Security JWT):** `8080`
- **ms-vidasalud-appointments:** `8081`
- **ms-vidasalud-catalog:** `8082`
- **ms-vidasalud-notifications:** `8083` (RabbitMQ + Kafka Audit Consumer)
- **ms-vidasalud-rabbit-admin:** `8084`
- **Kafka UI:** `8085`
- **ms-vidasalud-analytics:** `8086` (Kafka Consumers + REST Analytics)
- **ms-vidasalud-kafka-admin:** `8087` (AdminClient REST API)
- **RabbitMQ Management:** `15672` (`vidasalud` / `vidasalud-local`)
- **Kafka Brokers:** `9092`, `9093`, `9094`

---

## 3. Ejecución y pruebas rápidas

### Levantar toda la infraestructura y microservicios en Docker
```powershell
docker compose -f infra/compose.full.yml up -d --build
```

### Administrar tópicos y consumer groups vía `ms-vidasalud-kafka-admin` (puerto 8087)
```powershell
$headers = @{ "X-Admin-Key" = "vidasalud-admin-local-2026-key" }

# Listar tópicos
Invoke-RestMethod -Uri "http://localhost:8087/api/kafka-admin/topics" -Headers $headers

# Crear tópico personalizado
$body = @{ name = "vidasalud.demo.stream"; partitions = 3; replicationFactor = 3; configs = @{ "retention.ms" = "86400000"; "cleanup.policy" = "delete" } } | ConvertTo-Json -Depth 3
Invoke-RestMethod -Uri "http://localhost:8087/api/kafka-admin/topics" -Method POST -Headers $headers -ContentType "application/json" -Body $body

# Actualizar retención del tópico
$cfg = @{ configs = @{ "retention.ms" = "172800000" } } | ConvertTo-Json -Depth 3
Invoke-RestMethod -Uri "http://localhost:8087/api/kafka-admin/topics/vidasalud.demo.stream/configs" -Method PUT -Headers $headers -ContentType "application/json" -Body $cfg

# Inspeccionar consumer group (offsets y lag)
Invoke-RestMethod -Uri "http://localhost:8087/api/kafka-admin/consumer-groups/cg-vidasalud-analytics-appointments" -Headers $headers

# Eliminar tópico de prueba
Invoke-RestMethod -Uri "http://localhost:8087/api/kafka-admin/topics/vidasalud.demo.stream" -Method DELETE -Headers $headers
```
