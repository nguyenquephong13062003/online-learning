package com.learning.notification.support;

import static org.awaitility.Awaitility.await;

import com.learning.notification.support.ApiClient.User;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

/** Sends the events of the other services, the way their contracts describe them. */
public class EventSender {

  public static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";
  public static final String ATTEMPT_GRADED = "assessment.attempt.graded.v1";

  private final KafkaTemplate<Object, Object> kafka;
  private final JdbcClient jdbcClient;

  public EventSender(KafkaTemplate<Object, Object> kafka, JdbcClient jdbcClient) {
    this.kafka = kafka;
    this.jdbcClient = jdbcClient;
  }

  /** Returns once the message is handled. */
  public void deliver(String topic, UUID messageId, User student, Map<String, Object> fields)
      throws Exception {
    send(topic, messageId, student, fields);
    await()
        .atMost(Duration.ofSeconds(20))
        .until(() ->
            jdbcClient
                .sql("select exists(select 1 from processed_messages where message_id = :id)")
                .param("id", messageId)
                .query(Boolean.class)
                .single());
  }

  public void send(String topic, UUID messageId, User student, Map<String, Object> fields)
      throws Exception {
    var overrides = new HashMap<>(fields);
    overrides.put("messageId", messageId);
    overrides.put("studentId", student.id());
    kafka.send(topic, student.id().toString(), EventContract.message(topic, overrides)).get();
  }
}
