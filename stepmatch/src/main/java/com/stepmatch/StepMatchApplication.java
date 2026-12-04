package com.stepmatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StepMatchApplication {

	public static void main(String[] args) {
		SpringApplication.run(StepMatchApplication.class, args);
	}

}
