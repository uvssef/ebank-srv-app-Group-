package org.example.analyticsservice.streams;

import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.WindowStore;
import org.example.analyticsservice.events.KafkaTopicConfig;
import org.example.analyticsservice.events.OperationEvent;
import org.example.analyticsservice.model.AccountTotals;
import org.example.analyticsservice.model.GlobalStats;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.time.Duration;

// Topologie Kafka Streams : le flux "operations-topic" est agrégé dans 4 state stores,
// lus ensuite par l'API REST (interactive queries)
@Configuration
@EnableKafkaStreams
public class OperationsTopology {

    public static final String TOTAUX_COMPTE = "totaux-par-compte";
    public static final String TOTAUX_COMPTE_JOUR = "totaux-par-compte-et-jour";
    public static final String STATS_GLOBALES = "stats-globales";
    public static final String OPERATIONS_MINUTE = "operations-par-minute";
    public static final String GLOBAL = "BANQUE";

    private static final Serde<OperationEvent> EVENT = new JsonSerde<>(OperationEvent.class).noTypeInfo();
    private static final Serde<AccountTotals> TOTALS = new JsonSerde<>(AccountTotals.class).noTypeInfo();
    private static final Serde<GlobalStats> GLOBAL_STATS = new JsonSerde<>(GlobalStats.class).noTypeInfo();

    @Bean
    public KStream<String, OperationEvent> operations(StreamsBuilder builder) {
        // clé = id du compte (choisie par ebank-service)
        KStream<String, OperationEvent> operations = builder
                .stream(KafkaTopicConfig.TOPIC, Consumed.with(Serdes.String(), EVENT))
                .filter((accountId, event) -> event != null && event.accountId() != null);

        KGroupedStream<String, OperationEvent> parCompte = operations.groupByKey(Grouped.with(Serdes.String(), EVENT));

        // 1. totaux des débits et crédits par compte (depuis le début)
        parCompte.aggregate(AccountTotals::empty, (accountId, event, totals) -> totals.add(event),
                Materialized.<String, AccountTotals, KeyValueStore<Bytes, byte[]>>as(TOTAUX_COMPTE)
                        .withKeySerde(Serdes.String()).withValueSerde(TOTALS));

        // 2. totaux par compte et par jour (fenêtres d'un jour) : permet de choisir une période
        parCompte.windowedBy(TimeWindows.ofSizeAndGrace(Duration.ofDays(1), Duration.ofDays(1)))
                .aggregate(AccountTotals::empty, (accountId, event, totals) -> totals.add(event),
                        Materialized.<String, AccountTotals, WindowStore<Bytes, byte[]>>as(TOTAUX_COMPTE_JOUR)
                                .withKeySerde(Serdes.String()).withValueSerde(TOTALS)
                                .withRetention(Duration.ofDays(400)));

        // toutes les opérations sous une seule clé, pour les chiffres de la banque
        KGroupedStream<String, OperationEvent> banque = operations
                .groupBy((accountId, event) -> GLOBAL, Grouped.with(Serdes.String(), EVENT));

        // 3. statistiques globales et dernières opérations
        banque.aggregate(GlobalStats::empty, (key, event, stats) -> stats.add(event),
                Materialized.<String, GlobalStats, KeyValueStore<Bytes, byte[]>>as(STATS_GLOBALES)
                        .withKeySerde(Serdes.String()).withValueSerde(GLOBAL_STATS));

        // 4. nombre d'opérations par minute (fenêtres d'une minute)
        banque.windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofMinutes(1)))
                .count(Materialized.<String, Long, WindowStore<Bytes, byte[]>>as(OPERATIONS_MINUTE)
                        .withKeySerde(Serdes.String()).withValueSerde(Serdes.Long())
                        .withRetention(Duration.ofHours(1)));

        return operations;
    }
}
