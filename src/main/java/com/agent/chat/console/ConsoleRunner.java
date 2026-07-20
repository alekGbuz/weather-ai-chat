package com.agent.chat.console;

import com.agent.chat.service.ChatService;
import java.util.Scanner;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ConsoleRunner implements CommandLineRunner {

  @Autowired
  private ChatService chatService;

  @Override
  public void run(String... args) {
    Scanner scanner = new Scanner(System.in);
    System.out.println("Chat started. Type 'exit' to quit.");
    while (scanner.hasNextLine()) {
      String userInput = scanner.nextLine().trim();
      if (userInput.equalsIgnoreCase("exit")) break;
      if (userInput.isEmpty()) continue;

      System.out.println("Assistant: " + chatService.chat(userInput));
    }
    System.out.println("Goodbye.");
  }

}
