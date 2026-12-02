#!/usr/bin/env bash
set -euo pipefail

CONTAINER="${KAFKA_CONTAINER:-vidasalud-kafka-1}"
BOOTSTRAP="${KAFKA_BOOTSTRAP:-kafka1:29092}"
ACTION="${1:-list-topics}"
TARGET="${2:-vidasalud.appointments.events}"

case "$ACTION" in
  init)
    for pair in \
      "vidasalud.appointments.events:604800000" \
      "vidasalud.appointments.events.dlt:1209600000" \
      "vidasalud.analytics.metrics:2592000000" \
      "vidasalud.analytics.metrics.dlt:1209600000"; do
      TOPIC="${pair%%:*}"
      RETENTION="${pair##*:}"
      docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" \
        --create --if-not-exists --topic "$TOPIC" \
        --partitions 3 --replication-factor 3 \
        --config "retention.ms=$RETENTION" \
        --config "cleanup.policy=delete" \
        --config "min.insync.replicas=2"
    done
    ;;
  list-topics)
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --list
    ;;
  describe-topic)
    docker exec "$CONTAINER" kafka-topics --bootstrap-server "$BOOTSTRAP" --describe --topic "$TARGET"
    docker exec "$CONTAINER" kafka-configs --bootstrap-server "$BOOTSTRAP" --entity-type topics --entity-name "$TARGET" --describe
    ;;
  list-groups)
    docker exec "$CONTAINER" kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --list
    ;;
  describe-group)
    docker exec "$CONTAINER" kafka-consumer-groups --bootstrap-server "$BOOTSTRAP" --describe --group "$TARGET"
    ;;
  *)
    echo "Uso: $0 {init|list-topics|describe-topic <topic>|list-groups|describe-group <group>}"
    exit 1
    ;;
esac
