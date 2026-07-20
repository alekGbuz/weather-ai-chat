package com.agent.chat.service;

import com.agent.chat.model.TopicClassification;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

  private static final String FALLBACK =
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
    return weatherClient.prompt()
      .user(message)
      .call()
      .content();
  }

  private boolean isAboutWeather(String message) {
    TopicClassification result = classifierClient.prompt()
      .user(message)
      .call()
      .entity(TopicClassification.class);
    return Boolean.TRUE.equals(result != null ? result.weatherRelated() : null);
  }

}
