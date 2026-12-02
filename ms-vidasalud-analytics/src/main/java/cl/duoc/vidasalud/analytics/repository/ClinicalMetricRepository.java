package cl.duoc.vidasalud.analytics.repository;

import cl.duoc.vidasalud.analytics.domain.ClinicalMetricRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClinicalMetricRepository extends JpaRepository<ClinicalMetricRecord, Long> {
    boolean existsByEventId(String eventId);
    long countByMetricType(String metricType);
    List<ClinicalMetricRecord> findTop20ByOrderByOccurredAtDesc();
}
