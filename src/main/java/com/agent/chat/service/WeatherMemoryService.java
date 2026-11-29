package com.agent.chat.service;

import com.agent.chat.model.WeatherResponse;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class WeatherMemoryService {

  private static final String SELECT_ALL =
      "SELECT metadata::text FROM vector_store ORDER BY (metadata->>'storedAt')::bigint";

  @Autowired
  private VectorStore vectorStore;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Autowired
  private ObjectMapper objectMapper;

  public void store(WeatherResponse response) {
    Map<String, Object> metadata = new HashMap<>();
    putIfPresent(metadata, "city", response.city());
    putIfPresent(metadata, "date", response.date());
    putIfPresent(metadata, "condition", response.condition());
    putIfPresent(metadata, "highTemp", response.highTemp());
    putIfPresent(metadata, "lowTemp", response.lowTemp());
    putIfPresent(metadata, "humidity", response.humidity());
    putIfPresent(metadata, "wind", response.wind());
    metadata.put("storedAt", System.currentTimeMillis());
    vectorStore.add(List.of(new Document(formatContent(response), metadata)));
  }

  public List<WeatherResponse> getAll() {
    return jdbcTemplate.queryForList(SELECT_ALL, String.class).stream()
        .map(this::toWeatherResponse)
        .toList();
  }

  private WeatherResponse toWeatherResponse(String metadataJson) {
    try {
      Map<String, Object> m = objectMapper.readValue(metadataJson, new TypeReference<>() {});
      return new WeatherResponse(
          (String) m.get("city"), (String) m.get("date"), (String) m.get("condition"),
          (String) m.get("highTemp"), (String) m.get("lowTemp"),
          (String) m.get("humidity"), (String) m.get("wind"));
    } catch (Exception e) {
      throw new IllegalStateException("Failed to read weather metadata from vector store", e);
    }
  }

  private void putIfPresent(Map<String, Object> metadata, String key, String value) {
    if (value != null && !value.isBlank()) metadata.put(key, value);
  }

  private String formatContent(WeatherResponse r) {
    StringBuilder sb = new StringBuilder("Weather");
    if (r.city() != null) sb.append(" in ").append(r.city());
    if (r.date() != null) sb.append(" on ").append(r.date());
    sb.append(": ").append(r.condition());
    if (r.highTemp() != null) sb.append(", high ").append(r.highTemp());
    if (r.lowTemp() != null) sb.append(", low ").append(r.lowTemp());
    if (r.humidity() != null) sb.append(", humidity ").append(r.humidity());
    if (r.wind() != null) sb.append(", wind ").append(r.wind());
    return sb.toString();
  }

}
