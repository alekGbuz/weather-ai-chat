package com.agent.chat.service;

import com.agent.chat.configuration.ClientConfig;
import com.agent.chat.model.EvaluationResult;
import com.agent.chat.model.WeatherResponse;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class WeatherService {

  private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
  private static final int MAX_ATTEMPTS = 3;
  private static final int MAX_SCORE = 7;

  @Autowired
  @Qualifier("weatherClient")
  private ChatClient weatherClient;

  public EvaluationResult runEvalLoop(String userQuery) {
    String systemPrompt = ClientConfig.WEATHER_BASE_SYSTEM_PROMPT;
    EvaluationResult last = null;

    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      WeatherResponse response = weatherClient.prompt()
          .system(systemPrompt)
          .user(userQuery)
          .call()
          .entity(WeatherResponse.class);

      last = evaluate(attempt, response);
      log.info("[Eval] Attempt {}/{} | Score: {}/{} | Missing: {} | {}",
          attempt, MAX_ATTEMPTS, last.score(), MAX_SCORE, last.missingFields(),
          last.passed() ? "PASSED" : "FAILED");

      if (last.passed()) break;
      systemPrompt = buildEscalatedPrompt(attempt, last.missingFields());
    }

    return last;
  }

  EvaluationResult evaluate(int attempt, WeatherResponse response) {
    List<String> missing = new ArrayList<>();
    int score = 0;

    score += check(response, response != null ? response.city()      : null, "city",      missing);
    score += check(response, response != null ? response.date()      : null, "date",      missing);
    score += check(response, response != null ? response.condition() : null, "condition", missing);
    score += check(response, response != null ? response.highTemp()  : null, "high_temp", missing);
    score += check(response, response != null ? response.lowTemp()   : null, "low_temp",  missing);
    score += check(response, response != null ? response.humidity()  : null, "humidity",  missing);
    score += check(response, response != null ? response.wind()      : null, "wind",      missing);

    return new EvaluationResult(attempt, score, score == MAX_SCORE, missing, response);
  }

  private int check(WeatherResponse r, String value, String name, List<String> missing) {
    if (r != null && hasValue(value)) return 1;
    missing.add(name);
    return 0;
  }

  private boolean hasValue(String field) {
    return field != null && !field.isBlank();
  }

  private String buildEscalatedPrompt(int failedAttempt, List<String> missingFields) {
    String base = ClientConfig.WEATHER_BASE_SYSTEM_PROMPT;
    if (failedAttempt == 1) {
      return base + "\nIMPORTANT: The previous response was missing detail fields: " + missingFields
          + ". You MUST include ALL of these fields with non-null, non-empty values in your JSON response.";
    }
    return base + "\nCRITICAL: Two attempts have failed evaluation. Missing fields: " + missingFields
        + ". ALL of condition, humidity, wind are REQUIRED. Infer reasonable values from tool data if needed."
        + " Do not leave any of these fields null or empty.";
  }
}
