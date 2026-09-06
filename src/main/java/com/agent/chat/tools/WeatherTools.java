package com.agent.chat.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class WeatherTools {

  private static final Logger log = LoggerFactory.getLogger(WeatherTools.class);

  @Tool(description = "Get the current weather for a given city")
  public String getCurrentWeather(@ToolParam(description = "The city name, e.g. Madrid") String city) {
    log.info("getCurrentWeather invoked for city: {}", city);
    return "Sunny, 25°C, humidity 60%, wind 10 km/h NW in " + city;
  }

  @Tool(description = "Get a multi-day weather forecast for a given city")
  public String getForecast(
    @ToolParam(description = "The city name, e.g. Madrid") String city,
    @ToolParam(description = "Number of days to forecast as an integer, e.g. 3") int days) {
    log.info("getForecast invoked for city: {}, days: {}", city, days);
    return "Forecast for " + city + " over the next " + days + " days: mostly sunny with occasional clouds, humidity 55-70%, wind 8-15 km/h NW.";
  }

}
