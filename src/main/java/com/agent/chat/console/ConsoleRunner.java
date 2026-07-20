package com.agent.chat.console;

import com.agent.chat.service.ChatService;
import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ConsoleRunner implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(ConsoleRunner.class);

  @Autowired
  private ChatService chatService;

  @Override
  public void run(String... args) {
    Scanner scanner = new Scanner(System.in);
    log.info("Chat started. Type 'exit' to quit.");
    while (scanner.hasNextLine()) {
      String userInput = scanner.nextLine().trim();
      if (userInput.equalsIgnoreCase("exit")) break;
      if (userInput.isEmpty()) continue;

      log.info("Assistant: {}", chatService.chat(userInput));
    }
    log.info("Goodbye.");
  }

}
