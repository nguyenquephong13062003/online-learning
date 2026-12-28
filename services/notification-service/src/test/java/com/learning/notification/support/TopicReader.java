package com.learning.notification.support;

import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.listener.MessageListener;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads what this service really sent to Kafka. */
public class TopicReader {

  private final ConcurrentKafkaListenerContainerFactory<Object, Object> listenerFactory;
  private final JsonMapper jsonMapper;

  public TopicReader(
      ConcurrentKafkaListenerContainerFactory<Object, Object> listenerFactory,
      JsonMapper jsonMapper) {
    this.listenerFactory = listenerFactory;
    this.jsonMapper = jsonMapper;
  }

  /** Waits for at least {@code count} messages with this key and returns all of them in order. */
  public List<JsonNode> read(String topic, String key, int count) {
    List<JsonNode> received = new CopyOnWriteArrayList<>();
    MessageListener<Object, Object> listener =
        message -> {
          if (key.equals(message.key())) {
            received.add(jsonMapper.readTree(message.value().toString()));
          }
        };
    var container = listenerFactory.createContainer(topic);
    var consumerProperties = new Properties();
    consumerProperties.setProperty("auto.offset.reset", "earliest");
    container.getContainerProperties().setGroupId("test-" + UUID.randomUUID());
    container.getContainerProperties().setMessageListener(listener);
    container.getContainerProperties().setKafkaConsumerProperties(consumerProperties);
    container.start();
    try {
      await().atMost(Duration.ofSeconds(20)).until(() -> received.size() >= count);
    } finally {
      container.stop();
    }
    return received;
  }
}
