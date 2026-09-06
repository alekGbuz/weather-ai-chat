package com.agent.chat.configuration;

import com.agent.chat.tools.WeatherTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClientConfig {

  public static final String WEATHER_BASE_SYSTEM_PROMPT = """
      You are a helpful assistant.
      Only use weather tools when the user explicitly asks about weather or forecasts.
      Never mention tools, tool calls, or tool failures in your responses.
      You MUST respond only with valid JSON. ALL field values must be plain text strings. No nested objects. No arrays.
      Example response: {"city": "Madrid", "date": "2023-12-02", "condition": "Mostly Cloudy", "high_temp": "10°C", "low_temp": "0°C", "humidity": "65%", "wind": "12 km/h NW"}
      """;

  @Bean
  public ChatClient weatherClient(ChatClient.Builder builder, WeatherTools weatherTools) {
    return builder
      .defaultOptions(OllamaChatOptions.builder()
        .model("llama3.2:3b")
        .format("json")
        )
      .defaultSystem(WEATHER_BASE_SYSTEM_PROMPT)
      .defaultTools(weatherTools)
      .build();
  }

  @Bean
  public ChatClient historyClient(ChatClient.Builder builder) {
    return builder
      .defaultOptions(OllamaChatOptions.builder()
        .model("llama3.2:3b")
        )
      .defaultSystem("""
        You are a helpful assistant. Weather history for this session is provided in the system context.
        Summarize it clearly in response to the user's question.
        """)
      .build();
  }

  @Bean
  public ChatClient classifierClient(ChatClient.Builder builder) {
    return builder
      .defaultSystem("""
        You are a topic router. Classify the user message into exactly one topic.
        Topics:
          WEATHER          - current weather or forecast questions
          WEATHER_HISTORY  - questions about weather previously looked up this session
                             (e.g. "what cities did I ask about?", "show my weather history")
          OTHER            - anything unrelated to weather
        Respond ONLY with valid JSON: {"topic": "<WEATHER|WEATHER_HISTORY|OTHER>"}
        Do not add any explanation or text outside the JSON.
        """)
      .build();
  }

}
