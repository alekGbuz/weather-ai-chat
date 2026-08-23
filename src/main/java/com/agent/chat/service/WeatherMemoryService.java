package com.agent.chat.service;

import com.agent.chat.model.WeatherResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class WeatherMemoryService {

  private final List<WeatherResponse> history = new ArrayList<>();

  public void store(WeatherResponse response) {
    history.add(response);
  }

  public List<WeatherResponse> getAll() {
    return Collections.unmodifiableList(history);
  }

}
