# Tareas programadas

Una sola tarea (`TareasProgramadas.ejecutar`), con el cron en `application.yml` (`app.scheduling.cron`).

| Qué hace | Servicio | Idempotencia |
|---|---|---|
| Recordatorio de **24 h** a quienes tienen plaza | `InscripcionService.enviarRecordatorios()` | indicador `recordatorio_24h` en la inscripción |
| Recordatorio de **1 h** a quienes tienen plaza | idem | indicador `recordatorio_1h` |
| Pasa a **FINALIZADO** los eventos PUBLICADO que ya terminaron | `EventoService.finalizarEventosTerminados()` | `UPDATE … WHERE estado='PUBLICADO' AND fecha_fin < ahora` (Q4): la 2.ª ejecución no encuentra filas |

| Perfil | Cron | Frecuencia |
|---|---|---|
| por defecto | `0 0/15 * * * *` | cada 15 minutos |
| `dev` | `0 * * * * *` | cada minuto |

## Cómo probarlas
1. `docker compose down -v && docker compose up -d` (datos limpios).
2. `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`
3. En el log aparece `[tarea] inicio`, `recordatorios enviados: N` y `eventos pasados a FINALIZADO: N`.
   Con los datos de prueba, en el primer minuto:
   - El evento 9 (publicado pero terminado) pasa a FINALIZADO.
   - Los 2 inscritos con plaza del evento 2 (empieza en ~50 min) reciben recordatorio de 24 h y de 1 h.
   - Los 3 inscritos con plaza del evento 1 (empieza en ~23 h) reciben el de 24 h.
4. Espera otro minuto: los contadores salen a **0** (idempotencia). Comprueba con `GET /api/v1/notificaciones`.
