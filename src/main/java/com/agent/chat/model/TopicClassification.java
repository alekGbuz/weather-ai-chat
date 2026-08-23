package com.agent.chat.model;

public record TopicClassification(Topic topic) {
    public enum Topic { WEATHER, WEATHER_HISTORY, OTHER }
}
