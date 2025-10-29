package com.silaev.jackpot.config;

import com.silaev.jackpot.model.BetMessage;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.LongDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;

@TestConfiguration
public class TestKafkaConsumerConfig {
  @Value("${app.kafka.topic:jackpot-bets}")
  private String topic;

  @Bean
  public Consumer<Long, BetMessage> testBetConsumer(EmbeddedKafkaBroker embeddedKafkaBroker) {
    // 1. Create consumer props pointing to the embedded broker
    Map<String, Object> consumerProps =
        KafkaTestUtils.consumerProps(
            "test-group-" + UUID.randomUUID(), "true", embeddedKafkaBroker);
    consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

    // 2. Create typed consumer factory
    DefaultKafkaConsumerFactory<Long, BetMessage> factory =
        new DefaultKafkaConsumerFactory<>(
            consumerProps, new LongDeserializer(), new JsonDeserializer<>(BetMessage.class, false));

    // 3. Create the consumer instance
    Consumer<Long, BetMessage> consumer = factory.createConsumer();

    // 4. Subscribe to the topic
    consumer.subscribe(Collections.singleton(topic));

    return consumer;
  }
}
