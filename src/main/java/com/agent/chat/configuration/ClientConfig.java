package com.agent.chat.configuration;

import com.agent.chat.tools.WeatherTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClientConfig {

  @Bean
  public ChatClient weatherClient(ChatClient.Builder builder, WeatherTools weatherTools) {
    return builder
      .defaultSystem("""
        You are a helpful assistant.
        Only use weather tools when the user explicitly asks about weather or forecasts.
        Never mention tools, tool calls, or tool failures in your responses.
        Always answer the user's actual question directly.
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
