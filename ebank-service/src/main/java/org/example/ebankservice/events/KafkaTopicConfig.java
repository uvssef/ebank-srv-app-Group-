package org.example.ebankservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// Crée le topic au démarrage s'il n'existe pas (3 partitions)
@Configuration
public class KafkaTopicConfig {
    @Bean
    NewTopic operationsTopic() {
        return TopicBuilder.name(OperationEventPublisher.TOPIC).partitions(3).replicas(1).build();
    }
}
