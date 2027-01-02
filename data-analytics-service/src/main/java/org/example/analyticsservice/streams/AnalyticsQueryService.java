package org.example.analyticsservice.streams;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.kstream.Windowed;
import org.apache.kafka.streams.state.*;
import org.example.analyticsservice.model.AccountTotals;
import org.example.analyticsservice.model.GlobalStats;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Service;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

// Lecture des state stores de Kafka Streams (interactive queries)
@Service
public class AnalyticsQueryService {
    private final StreamsBuilderFactoryBean factoryBean;

    public AnalyticsQueryService(StreamsBuilderFactoryBean factoryBean) {
        this.factoryBean = factoryBean;
    }

    // Statistiques de la banque + opérations par minute sur les 10 dernières minutes
    public Map<String, Object> snapshot() {
        Map<String, Object> result = new LinkedHashMap<>();
        GlobalStats stats = GlobalStats.empty();
        List<Map<String, Object>> timeline = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        try {
            ReadOnlyKeyValueStore<String, GlobalStats> global =
                    store(OperationsTopology.STATS_GLOBALES, QueryableStoreTypes.keyValueStore());
            GlobalStats value = global.get(OperationsTopology.GLOBAL);
            if (value != null) stats = value;

            ReadOnlyWindowStore<String, Long> perMinute =
                    store(OperationsTopology.OPERATIONS_MINUTE, QueryableStoreTypes.windowStore());
            for (int i = 9; i >= 0; i--) {
                LocalDateTime minute = now.minusMinutes(i);
                Long count = perMinute.fetch(OperationsTopology.GLOBAL, toInstant(minute).toEpochMilli());
                timeline.add(Map.of("minute", minute.toLocalTime().toString(), "count", count == null ? 0 : count));
            }
            result.put("ready", true);
        } catch (InvalidStateStoreException e) {
            // Kafka Streams démarre encore (restauration des stores)
            result.put("ready", false);
        }
        result.put("totalOperations", stats.totalOperations());
        result.put("debitCount", stats.debitCount());
        result.put("creditCount", stats.creditCount());
        result.put("totalDebit", stats.totalDebit());
        result.put("totalCredit", stats.totalCredit());
        result.put("timeline", timeline);
        result.put("lastOperations", stats.lastOperations());
        return result;
    }

    // Totaux des débits et crédits par compte : depuis le début, ou entre deux dates (incluses)
    public List<AccountTotals> totalsByAccount(LocalDate debut, LocalDate fin) {
        Map<String, AccountTotals> totals = new TreeMap<>();
        try {
            if (debut == null && fin == null) {
                ReadOnlyKeyValueStore<String, AccountTotals> store =
                        store(OperationsTopology.TOTAUX_COMPTE, QueryableStoreTypes.keyValueStore());
                try (KeyValueIterator<String, AccountTotals> it = store.all()) {
                    it.forEachRemaining(kv -> totals.put(kv.key, kv.value));
                }
            } else {
                ReadOnlyWindowStore<String, AccountTotals> store =
                        store(OperationsTopology.TOTAUX_COMPTE_JOUR, QueryableStoreTypes.windowStore());
                Instant from = toInstant((debut != null ? debut : LocalDate.now().minusDays(399)).atStartOfDay());
                // jusqu'à la fin du jour "fin" (inclus)
                Instant to = toInstant((fin != null ? fin : LocalDate.now()).plusDays(1).atStartOfDay()).minusMillis(1);
                // une fenêtre par compte et par jour : on additionne les jours de la période
                try (KeyValueIterator<Windowed<String>, AccountTotals> it = store.fetchAll(from, to)) {
                    while (it.hasNext()) {
                        KeyValue<Windowed<String>, AccountTotals> kv = it.next();
                        totals.merge(kv.key.key(), kv.value, AccountTotals::plus);
                    }
                }
            }
        } catch (InvalidStateStoreException e) {
            return List.of();
        }
        return new ArrayList<>(totals.values());
    }

    private <T> T store(String name, QueryableStoreType<T> type) {
        KafkaStreams streams = factoryBean.getKafkaStreams();
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING)
            throw new InvalidStateStoreException("Kafka Streams n'est pas encore prêt");
        return streams.store(StoreQueryParameters.fromNameAndType(name, type));
    }

    private static Instant toInstant(LocalDateTime dateTime) {
        return dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }
}
