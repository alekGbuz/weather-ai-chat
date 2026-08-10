package com.agent.chat.service;

import com.agent.chat.model.TopicClassification;
import com.agent.chat.model.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

  private static final Logger log = LoggerFactory.getLogger(ChatService.class);

  static final String FALLBACK =
    "I'm sorry, I can only answer questions about weather and forecasts.";

  @Autowired
  @Qualifier("weatherClient")
  private ChatClient weatherClient;

  @Autowired
  @Qualifier("classifierClient")
  private ChatClient classifierClient;

  public String chat(String message) {
    if (!isAboutWeather(message)) {
      return FALLBACK;
    }
    WeatherResponse response = weatherClient.prompt()
      .user(message)
      .call()
      .entity(WeatherResponse.class);
    log.info("Weather client response: {}", response);
    return response != null && response.condition() != null ? formatWeatherResponse(response) : FALLBACK;
  }

  private String formatWeatherResponse(WeatherResponse r) {
    StringBuilder sb = new StringBuilder();
    if (r.date() != null) sb.append(r.date()).append(": ");
    sb.append(r.condition());
    if (r.highTemp() != null) sb.append(", High: ").append(r.highTemp());
    if (r.lowTemp() != null) sb.append(", Low: ").append(r.lowTemp());
    return sb.toString();
  }

  private boolean isAboutWeather(String message) {
    TopicClassification result = classifierClient.prompt()
      .user(message)
      .call()
      .entity(TopicClassification.class);
    return Boolean.TRUE.equals(result != null ? result.weatherRelated() : null);
  }

}
