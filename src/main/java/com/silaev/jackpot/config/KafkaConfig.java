package com.silaev.jackpot.config;

import com.silaev.jackpot.model.BetMessage;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.LongDeserializer;
import org.apache.kafka.common.serialization.LongSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {
  @Value("${app.kafka.topic:jackpot-bets}")
  private String topic;

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  @Value("${app.kafka.dlq-topic:jackpot-bets.DLT}")
  private String dlqTopic;

  @Value("${spring.kafka.consumer.group-id}")
  private String consumerGroup;

  @Value("${app.kafka.partitions:3}")
  private int partitions;

  @Bean
  public ProducerFactory<Long, BetMessage> producerFactory() {
    Map<String, Object> props = new HashMap<>();
    props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, LongSerializer.class);
    props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
    props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);
    props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
    props.put(ProducerConfig.ACKS_CONFIG, "all");
    props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 5000); // 5 seconds

    return new DefaultKafkaProducerFactory<>(props);
  }

  @Bean
  public KafkaTemplate<Long, BetMessage> kafkaTemplate() {
    final KafkaTemplate<Long, BetMessage> kafkaTemplate = new KafkaTemplate<>(producerFactory());
    kafkaTemplate.setDefaultTopic(topic);
    return kafkaTemplate;
  }

  @Bean
  public ConsumerFactory<Long, BetMessage> consumerFactory() {
    Map<String, Object> props = new HashMap<>();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, LongDeserializer.class);
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
    props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
    props.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroup);
    props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 10); // batch size
    // other tuning: max.poll.records, fetch.min.bytes etc.
    return new DefaultKafkaConsumerFactory<>(
        props, new LongDeserializer(), new JsonDeserializer<>(BetMessage.class));
  }

  @Bean
  public ConcurrentKafkaListenerContainerFactory<Long, BetMessage> kafkaListenerContainerFactory(
      KafkaTemplate<Long, BetMessage> template) {
    final ConcurrentKafkaListenerContainerFactory<Long, BetMessage> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(consumerFactory());
    factory.setBatchListener(true);
    factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
    factory.setConcurrency(partitions);

    // -----------------------------
    // DLQ without retry
    // -----------------------------
    final DeadLetterPublishingRecoverer recoverer =
        new DeadLetterPublishingRecoverer(
            template, (record, exception) -> new TopicPartition(dlqTopic, record.partition()));

    // DefaultErrorHandler with no retry (0 attempts)
    final DefaultErrorHandler errorHandler =
        new DefaultErrorHandler(recoverer, new FixedBackOff(0L, 0L));

    factory.setCommonErrorHandler(errorHandler);

    return factory;
  }
}
