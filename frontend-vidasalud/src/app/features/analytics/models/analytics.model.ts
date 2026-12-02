export interface AnalyticsSummary {
  totalAppointmentEvents: number;
  totalMetricEvents: number;
  boxReservations: number;
  eventsByStatus: Record<string, number>;
  metricsByType: Record<string, number>;
}
