package com.agent.chat.model;

import java.util.List;

public record EvaluationResult(
    int attempt,
    int score,
    boolean passed,
    List<String> missingFields,
    WeatherResponse response
) {}
