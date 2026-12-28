package com.learning.notification.support;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Builds and checks messages with the schemas published in contracts/events. */
public final class EventContract {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private EventContract() {}

  /** The published example with some fields replaced. */
  public static String message(String topic, Map<String, ?> overrides) throws Exception {
    ObjectNode message = (ObjectNode) schema(topic).at("/examples/0").deepCopy();
    overrides.forEach((field, value) -> message.set(field, JSON.valueToTree(value)));
    return JSON.writeValueAsString(message);
  }

  public static Set<String> requiredFields(String topic) throws Exception {
    var fields = new TreeSet<String>();
    schema(topic).get("required").forEach(field -> fields.add(field.asString()));
    return fields;
  }

  public static Set<String> allFields(String topic) throws Exception {
    return new TreeSet<>(schema(topic).get("properties").propertyNames());
  }

  private static JsonNode schema(String topic) throws Exception {
    return JSON.readTree(
        Files.readString(Path.of("../../contracts/events/" + topic + ".schema.json")));
  }
}
