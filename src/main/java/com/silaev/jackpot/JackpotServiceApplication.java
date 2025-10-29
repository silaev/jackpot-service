package com.silaev.jackpot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class JackpotServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(JackpotServiceApplication.class, args);
  }
}
