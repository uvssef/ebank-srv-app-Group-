package org.example.analyticsservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// Le topic est aussi déclaré ici : si ce service démarre avant ebank-service,
// il reçoit quand même ses 3 partitions
@Configuration
public class KafkaTopicConfig {
    public static final String TOPIC = "operations-topic";

    @Bean
    NewTopic operationsTopic() {
        return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
    }
}
