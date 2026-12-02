package cl.duoc.vidasalud.notifications.service;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registro acotado de eventos ya procesados para garantizar idempotencia en consumidores.
 */
@Component
public class IdempotencyGuard {
    private static final int MAX_TRACKED_EVENTS = 10_000;

    private final Map<String, Boolean> processedIds = Collections.synchronizedMap(
            new LinkedHashMap<>(1024, 0.75f, false) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > MAX_TRACKED_EVENTS;
                }
            }
    );

    /**
     * Registra la combinación flujo + eventId si no había sido procesada antes.
     *
     * @return true si es nuevo y debe procesarse; false si es duplicado.
     */
    public boolean tryAcquire(String flowName, String eventId) {
        if (eventId == null || eventId.isBlank() || "N/A".equals(eventId)) {
            return true;
        }
        String key = flowName + ":" + eventId;
        synchronized (processedIds) {
            if (processedIds.containsKey(key)) {
                return false;
            }
            processedIds.put(key, Boolean.TRUE);
            return true;
        }
    }
}
