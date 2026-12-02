package cl.duoc.vidasalud.analytics.repository;

import cl.duoc.vidasalud.analytics.domain.AppointmentAnalyticsRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentAnalyticsRepository extends JpaRepository<AppointmentAnalyticsRecord, Long> {
    boolean existsByEventId(String eventId);
    long countByCurrentStatus(String currentStatus);
    List<AppointmentAnalyticsRecord> findTop20ByOrderByOccurredAtDesc();
}
