package com.agent.chat.service;

import com.agent.chat.model.TopicClassification;
import com.agent.chat.model.TopicClassification.Topic;
import com.agent.chat.model.WeatherResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

  @Mock(answer = RETURNS_DEEP_STUBS)
  private ChatClient weatherClient;

  @Mock(answer = RETURNS_DEEP_STUBS)
  private ChatClient classifierClient;

  @Mock(answer = RETURNS_DEEP_STUBS)
  private ChatClient historyClient;

  @Mock
  private WeatherMemoryService weatherMemoryService;

  @InjectMocks
  private ChatService chatService;

  @Test
  void chat_whenWeatherQuestion_returnsWeatherResponse() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(new TopicClassification(Topic.WEATHER));
    when(weatherClient.prompt().user(anyString()).call().entity(WeatherResponse.class))
      .thenReturn(new WeatherResponse("Madrid", "2023-12-02", "Sunny", "25°C", "15°C"));

    String result = chatService.chat("What is the weather in Madrid?");

    assertThat(result).isEqualTo("Madrid 2023-12-02: Sunny, High: 25°C, Low: 15°C");
    verify(weatherMemoryService).store(new WeatherResponse("Madrid", "2023-12-02", "Sunny", "25°C", "15°C"));
  }

  @Test
  void chat_whenHistoryQuestion_returnsHistorySummary() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(new TopicClassification(Topic.WEATHER_HISTORY));
    when(weatherMemoryService.getAll())
      .thenReturn(List.of(new WeatherResponse("Madrid", "2023-12-02", "Sunny", "25°C", "15°C")));
    when(historyClient.prompt().system(anyString()).user(anyString()).call().content())
      .thenReturn("You asked about Madrid on 2023-12-02: Sunny, High: 25°C, Low: 15°C");

    String result = chatService.chat("What weather data have I asked about?");

    assertThat(result).isEqualTo("You asked about Madrid on 2023-12-02: Sunny, High: 25°C, Low: 15°C");
    verify(weatherClient, never()).prompt();
    verify(weatherMemoryService, never()).store(any());
  }

  @Test
  void chat_whenOffTopicQuestion_returnsFallback() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(new TopicClassification(Topic.OTHER));

    String result = chatService.chat("I want to buy a car.");

    assertThat(result).isEqualTo(ChatService.FALLBACK);
    verify(weatherClient, never()).prompt();
    verify(weatherMemoryService, never()).store(any());
  }

  @Test
  void chat_whenClassifierReturnsNull_returnsFallback() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(null);

    String result = chatService.chat("Something unrelated.");

    assertThat(result).isEqualTo(ChatService.FALLBACK);
    verify(weatherClient, never()).prompt();
    verify(weatherMemoryService, never()).store(any());
  }

}
