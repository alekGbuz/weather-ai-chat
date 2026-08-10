package com.agent.chat.service;

import com.agent.chat.model.TopicClassification;
import com.agent.chat.model.WeatherResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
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

  @InjectMocks
  private ChatService chatService;

  @Test
  void chat_whenWeatherQuestion_returnsWeatherResponse() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(new TopicClassification(true));
    when(weatherClient.prompt().user(anyString()).call().entity(WeatherResponse.class))
      .thenReturn(new WeatherResponse("2023-12-02", "Sunny", "25°C", "15°C"));

    String result = chatService.chat("What is the weather in Madrid?");

    assertThat(result).isEqualTo("2023-12-02: Sunny, High: 25°C, Low: 15°C");
  }

  @Test
  void chat_whenOffTopicQuestion_returnsFallback() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(new TopicClassification(false));

    String result = chatService.chat("I want to buy a car.");

    assertThat(result).isEqualTo(ChatService.FALLBACK);
    verify(weatherClient, never()).prompt();
  }

  @Test
  void chat_whenClassifierReturnsNull_returnsFallback() {
    when(classifierClient.prompt().user(anyString()).call()
      .entity(TopicClassification.class))
      .thenReturn(null);

    String result = chatService.chat("Something unrelated.");

    assertThat(result).isEqualTo(ChatService.FALLBACK);
    verify(weatherClient, never()).prompt();
  }

}
