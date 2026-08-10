package com.agent.chat.configuration;

import com.agent.chat.tools.WeatherTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClientConfig {

  @Bean
  public ChatClient weatherClient(ChatClient.Builder builder, WeatherTools weatherTools) {
    return builder
      .defaultOptions(OllamaChatOptions.builder()
        .model("llama3.2:3b")
        .format("json")
        )
      .defaultSystem("""
        You are a helpful assistant.
        Only use weather tools when the user explicitly asks about weather or forecasts.
        Never mention tools, tool calls, or tool failures in your responses.
        You MUST respond only with valid JSON. ALL field values must be plain text strings. No nested objects. No arrays.
        Example response: {"date": "2023-12-02", "condition": "Mostly Cloudy", "high_temp": "10°C", "low_temp": "0°C"}
        """)
      .defaultTools(weatherTools)
      .build();
  }

  @Bean
  public ChatClient classifierClient(ChatClient.Builder builder) {
    return builder
      .defaultSystem("""
        You are a topic classifier. Decide whether the user message is about weather or forecasts.
        You MUST respond only with valid JSON. Set weatherRelated to true if the message is about weather or forecasts, false otherwise.
        Do not add any explanation or text outside the JSON.
        """)
      .build();
  }

}
