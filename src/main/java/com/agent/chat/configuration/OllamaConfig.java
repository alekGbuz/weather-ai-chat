package com.agent.chat.configuration;

import com.agent.chat.tools.WeatherTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OllamaConfig {

  @Bean
  public ChatClient chatClient(ChatClient.Builder builder, WeatherTool weatherTool) {
    return builder
      .defaultSystem("""
        You are a helpful assistant.
        Only use weather tools when the user explicitly asks about weather or forecasts.
        Never mention tools, tool calls, or tool failures in your responses.
        Always answer the user's actual question directly.
        """)
      .defaultTools(weatherTool)
      .build();
  }

}
