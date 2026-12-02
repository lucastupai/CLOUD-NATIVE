param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("init", "list-topics", "describe-topic", "alter-retention", "list-groups", "describe-group", "delete-topic")]
    [string]$Action,
    [string]$Topic = "vidasalud.appointments.events",
    [string]$Group = "cg-vidasalud-analytics-appointments",
    [int]$Partitions = 3,
    [int]$ReplicationFactor = 3,
    [string]$RetentionMs = "604800000",
    [string]$Container = "vidasalud-kafka-1",
    [string]$Bootstrap = "kafka1:29092"
)

switch ($Action) {
    "init" {
        $topics = @(
            @{ Name = "vidasalud.appointments.events"; Retention = "604800000" },
            @{ Name = "vidasalud.appointments.events.dlt"; Retention = "1209600000" },
            @{ Name = "vidasalud.analytics.metrics"; Retention = "2592000000" },
            @{ Name = "vidasalud.analytics.metrics.dlt"; Retention = "1209600000" }
        )
        foreach ($t in $topics) {
            docker exec $Container kafka-topics --bootstrap-server $Bootstrap `
                --create --if-not-exists `
                --topic $t.Name `
                --partitions $Partitions `
                --replication-factor $ReplicationFactor `
                --config "retention.ms=$($t.Retention)" `
                --config "cleanup.policy=delete" `
                --config "min.insync.replicas=2"
        }
    }
    "list-topics" {
        docker exec $Container kafka-topics --bootstrap-server $Bootstrap --list
    }
    "describe-topic" {
        docker exec $Container kafka-topics --bootstrap-server $Bootstrap --describe --topic $Topic
        docker exec $Container kafka-configs --bootstrap-server $Bootstrap --entity-type topics --entity-name $Topic --describe
    }
    "alter-retention" {
        docker exec $Container kafka-configs --bootstrap-server $Bootstrap `
            --entity-type topics --entity-name $Topic --alter --add-config "retention.ms=$RetentionMs"
    }
    "list-groups" {
        docker exec $Container kafka-consumer-groups --bootstrap-server $Bootstrap --list
    }
    "describe-group" {
        docker exec $Container kafka-consumer-groups --bootstrap-server $Bootstrap --describe --group $Group
    }
    "delete-topic" {
        docker exec $Container kafka-topics --bootstrap-server $Bootstrap --delete --topic $Topic
    }
}
