package com.ironvault.merchants;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IronvaultMerchantsApplication {

	public static void main(String[] args) {
		SpringApplication.run(IronvaultMerchantsApplication.class, args);
	}

}
