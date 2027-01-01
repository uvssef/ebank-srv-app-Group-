package org.example.ebankservice.events;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

// Producteur Kafka : envoie un OperationEvent dans le topic après chaque opération
@Component
@Slf4j
public class OperationEventPublisher {
    public static final String TOPIC = "operations-topic";
    private final KafkaTemplate<String, OperationEvent> kafkaTemplate;

    public OperationEventPublisher(KafkaTemplate<String, OperationEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(OperationEvent event) {
        // clé = id du compte : les opérations d'un compte restent dans la même partition (ordre garanti)
        kafkaTemplate.send(TOPIC, event.accountId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) log.warn("Événement non envoyé à Kafka : {}", ex.getMessage());
                    else log.info("Événement envoyé : {} {} sur {}", event.type(), event.amount(), event.accountId());
                });
    }
}
