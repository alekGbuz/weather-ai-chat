package com.agent.chat.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record WeatherResponse(
    String city,
    String date,
    String condition,
    @JsonProperty("high_temp") String highTemp,
    @JsonProperty("low_temp") String lowTemp,
    String humidity,
    String wind
) {}
