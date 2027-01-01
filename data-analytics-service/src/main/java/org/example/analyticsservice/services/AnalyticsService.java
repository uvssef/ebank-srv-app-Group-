package org.example.analyticsservice.services;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.example.analyticsservice.events.KafkaTopicConfig;
import org.example.analyticsservice.events.OperationEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.ConsumerSeekAware;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// Consommateur Kafka : met à jour les statistiques à chaque événement reçu.
// Les stats sont en mémoire : au démarrage, on relit tout l'historique du topic pour les reconstruire.
@Service
@Slf4j
public class AnalyticsService implements ConsumerSeekAware {

    private long totalOperations;
    private long debitCount;
    private long creditCount;
    private double totalDebit;
    private double totalCredit;
    private final Map<String, Long> operationsByAccount = new HashMap<>();
    // nombre d'opérations par minute (fenêtre glissante de 10 minutes)
    private final Map<LocalDateTime, Long> perMinute = new HashMap<>();
    private final Deque<OperationEvent> lastOperations = new ArrayDeque<>();
    private final Set<TopicPartition> replayed = ConcurrentHashMap.newKeySet();

    // Première attribution d'une partition : on repart du début (Kafka garde les messages)
    @Override
    public void onPartitionsAssigned(Map<TopicPartition, Long> assignments, ConsumerSeekCallback callback) {
        List<TopicPartition> fresh = assignments.keySet().stream().filter(replayed::add).toList();
        if (!fresh.isEmpty()) callback.seekToBeginning(fresh);
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC, groupId = "data-analytics-group")
    public synchronized void onOperation(OperationEvent event) {
        log.info("Événement reçu : {} {} sur {}", event.type(), event.amount(), event.accountId());
        totalOperations++;
        if ("DEBIT".equals(event.type())) {
            debitCount++;
            totalDebit += event.amount();
        } else {
            creditCount++;
            totalCredit += event.amount();
        }
        operationsByAccount.merge(event.accountId(), 1L, Long::sum);
        // on compte à la minute réelle de l'opération (pas à la réception)
        LocalDateTime minute = (event.date() != null ? event.date() : LocalDateTime.now()).truncatedTo(ChronoUnit.MINUTES);
        perMinute.merge(minute, 1L, Long::sum);
        lastOperations.addFirst(event);
        while (lastOperations.size() > 10) lastOperations.removeLast();
    }

    // Instantané des statistiques, envoyé au frontend
    public synchronized Map<String, Object> snapshot() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        perMinute.keySet().removeIf(t -> t.isBefore(now.minusMinutes(9)));
        List<Map<String, Object>> timeline = new ArrayList<>();
        for (int i = 9; i >= 0; i--) {
            LocalDateTime t = now.minusMinutes(i);
            timeline.add(Map.of("minute", t.toLocalTime().toString(), "count", perMinute.getOrDefault(t, 0L)));
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalOperations", totalOperations);
        stats.put("debitCount", debitCount);
        stats.put("creditCount", creditCount);
        stats.put("totalDebit", totalDebit);
        stats.put("totalCredit", totalCredit);
        stats.put("operationsByAccount", new TreeMap<>(operationsByAccount));
        stats.put("timeline", timeline);
        stats.put("lastOperations", new ArrayList<>(lastOperations));
        return stats;
    }
}
