package com.progressrail.lts.events.ms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

import javax.annotation.PostConstruct;
import java.util.TimeZone;

@EnableFeignClients
@SpringBootApplication
@EnableAsync
public class LtsEventsMsApplication {

	public static void main(String[] args) {
		SpringApplication.run(LtsEventsMsApplication.class, args);
	}

	@PostConstruct
	public void init(){
		// Setting default timezone to utc
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
	}

}