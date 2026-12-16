package com.voteconnect.voteconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VoteconnectApplication {

	public static void main(String[] args) {
		SpringApplication.run(VoteconnectApplication.class, args);
	}
}