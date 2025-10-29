package com.silaev.jackpot.consumer;

import com.silaev.jackpot.model.BetMessage;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class Cons {
  @KafkaListener(
      topics = "${app.kafka.dlq-topic}",
      groupId = "jackpot-dlq-processor-group",
      containerFactory = "kafkaListenerContainerFactory")
  public void listen(List<ConsumerRecord<String, BetMessage>> records, Acknowledgment ack) {

    for (ConsumerRecord<String, BetMessage> record : records) {
      record.value();
    }

    ack.acknowledge();
  }
}
