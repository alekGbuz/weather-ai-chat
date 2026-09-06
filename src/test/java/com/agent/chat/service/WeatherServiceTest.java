package com.agent.chat.service;

import com.agent.chat.model.EvaluationResult;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherServiceTest {

  @Mock(answer = RETURNS_DEEP_STUBS)
  private ChatClient weatherClient;

  @InjectMocks
  private WeatherService service;

  private static final WeatherResponse FULL_RESPONSE =
      new WeatherResponse("London", "2024-01-15", "Overcast", "8°C", "3°C", "78%", "20 km/h SW");

  private static final WeatherResponse MISSING_DETAIL_RESPONSE =
      new WeatherResponse("London", "2024-01-15", "Overcast", "8°C", "3°C", null, null);

  @Test
  void evalLoop_passesOnFirstAttempt() {
    when(weatherClient.prompt().system(anyString()).user(anyString()).call()
        .entity(WeatherResponse.class))
        .thenReturn(FULL_RESPONSE);

    EvaluationResult result = service.runEvalLoop("weather in London");

    assertThat(result.passed()).isTrue();
    assertThat(result.score()).isEqualTo(7);
    assertThat(result.attempt()).isEqualTo(1);
    assertThat(result.missingFields()).isEmpty();
    verify(weatherClient.prompt().system(anyString()).user(anyString()).call(), times(1))
        .entity(WeatherResponse.class);
  }

  @Test
  void evalLoop_retriesAndPassesOnSecondAttempt() {
    when(weatherClient.prompt().system(anyString()).user(anyString()).call()
        .entity(WeatherResponse.class))
        .thenReturn(MISSING_DETAIL_RESPONSE, FULL_RESPONSE);

    EvaluationResult result = service.runEvalLoop("weather in London");

    assertThat(result.passed()).isTrue();
    assertThat(result.attempt()).isEqualTo(2);
    assertThat(result.score()).isEqualTo(7);
  }

  @Test
  void evalLoop_stopsAt3FailedAttempts() {
    when(weatherClient.prompt().system(anyString()).user(anyString()).call()
        .entity(WeatherResponse.class))
        .thenReturn(MISSING_DETAIL_RESPONSE, MISSING_DETAIL_RESPONSE, MISSING_DETAIL_RESPONSE);

    EvaluationResult result = service.runEvalLoop("weather in London");

    assertThat(result.passed()).isFalse();
    assertThat(result.attempt()).isEqualTo(3);
    assertThat(result.score()).isEqualTo(5);
    assertThat(result.missingFields()).containsExactly("humidity", "wind");
  }

  @Test
  void evalLoop_nullResponse_countedAsMiss() {
    when(weatherClient.prompt().system(anyString()).user(anyString()).call()
        .entity(WeatherResponse.class))
        .thenReturn(null, null, null);

    EvaluationResult result = service.runEvalLoop("weather in London");

    assertThat(result.passed()).isFalse();
    assertThat(result.score()).isEqualTo(0);
    assertThat(result.missingFields()).containsExactly("city", "date", "condition", "high_temp", "low_temp", "humidity", "wind");
    assertThat(result.response()).isNull();
  }

  @Test
  void evaluate_allFieldsPresent_passed() {
    EvaluationResult result = service.evaluate(1, FULL_RESPONSE);

    assertThat(result.passed()).isTrue();
    assertThat(result.score()).isEqualTo(7);
    assertThat(result.missingFields()).isEmpty();
  }

  @Test
  void evaluate_missingHumidityAndWind_scoreFive() {
    EvaluationResult result = service.evaluate(1, MISSING_DETAIL_RESPONSE);

    assertThat(result.passed()).isFalse();
    assertThat(result.score()).isEqualTo(5);
    assertThat(result.missingFields()).containsExactlyInAnyOrder("humidity", "wind");
  }
}
