package com.nexahome;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class NexaHomeApplication {
	public static void main(String[] args) {
		SpringApplication.run(NexaHomeApplication.class, args);
	}
}
