package com.silaev.jackpot.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

  @Value("${app.kafka.topic:jackpot-bets}")
  private String topic;

  @Value("${app.kafka.partitions:3}")
  private int partitions;

  @Value("${app.kafka.dlq-topic:jackpot-bets.DLT}")
  private String dlq;

  @Bean
  public NewTopic jackpotBetsTopic() {
    return TopicBuilder.name(topic).partitions(partitions).replicas(3).build();
  }

  @Bean
  public NewTopic jackpotDLQTopic() {
    return TopicBuilder.name(dlq).partitions(Math.max(1, partitions)).replicas(3).build();
  }
}
