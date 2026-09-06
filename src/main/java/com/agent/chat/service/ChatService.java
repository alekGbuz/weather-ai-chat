package com.agent.chat.service;

import com.agent.chat.model.EvaluationResult;
import com.agent.chat.model.TopicClassification;
import com.agent.chat.model.TopicClassification.Topic;
import com.agent.chat.model.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatService {

  private static final Logger log = LoggerFactory.getLogger(ChatService.class);

  static final String FALLBACK =
    "I'm sorry, I can only answer questions about weather and forecasts.";

  @Autowired
  @Qualifier("classifierClient")
  private ChatClient classifierClient;

  @Autowired
  @Qualifier("historyClient")
  private ChatClient historyClient;

  @Autowired
  private WeatherMemoryService weatherMemoryService;

  @Autowired
  private WeatherService weatherService;

  public String chat(String message) {
    TopicClassification classification = classify(message);
    Topic topic = classification != null ? classification.topic() : Topic.OTHER;
    log.info("Classified topic: {}", topic);
    return switch (topic) {
      case WEATHER -> handleWeather(message);
      case WEATHER_HISTORY -> handleHistory(message);
      case OTHER -> FALLBACK;
    };
  }

  private String handleWeather(String message) {
    EvaluationResult result = weatherService.runEvalLoop(message);
    WeatherResponse response = result.response();
    log.info("Weather eval result: attempt={}, score={}/7, passed={}", result.attempt(), result.score(), result.passed());
    if (response != null && response.condition() != null) {
      weatherMemoryService.store(response);
      return formatWeatherResponse(response) + "\n" + formatEvalNotification(result);
    }
    return FALLBACK;
  }

  private String formatEvalNotification(EvaluationResult result) {
    if (result.passed()) {
      return "[Quality: " + result.score() + "/7 | Passed on attempt " + result.attempt() + "]";
    }
    return "[Quality: " + result.score() + "/7 | Incomplete after " + result.attempt()
        + " attempts | Missing: " + result.missingFields() + "]";
  }

  private String handleHistory(String message) {
    String historyData = formatHistory();
    return historyClient.prompt()
      .system("Weather history from this session:\n" + historyData)
      .user(message)
      .call()
      .content();
  }

  private TopicClassification classify(String message) {
    return classifierClient.prompt()
      .user(message)
      .call()
      .entity(TopicClassification.class);
  }

  private String formatHistory() {
    List<WeatherResponse> history = weatherMemoryService.getAll();
    if (history.isEmpty()) return "No weather data has been looked up this session.";
    return history.stream()
      .map(this::formatWeatherResponse)
      .collect(Collectors.joining("\n"));
  }

  private String formatWeatherResponse(WeatherResponse r) {
    StringBuilder sb = new StringBuilder();
    if (r.city() != null) sb.append(r.city()).append(" ");
    if (r.date() != null) sb.append(r.date()).append(": ");
    sb.append(r.condition());
    if (r.highTemp() != null) sb.append(", High: ").append(r.highTemp());
    if (r.lowTemp() != null) sb.append(", Low: ").append(r.lowTemp());
    if (r.humidity() != null) sb.append(", Humidity: ").append(r.humidity());
    if (r.wind() != null) sb.append(", Wind: ").append(r.wind());
    return sb.toString();
  }

}
