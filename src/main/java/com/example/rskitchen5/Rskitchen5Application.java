package com.example.rskitchen5;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import java.util.TimeZone;

@SpringBootApplication
@EnableMethodSecurity
public class Rskitchen5Application {

	@Value("${app.timezone:America/Bogota}")
	private String appTimezone;

	@PostConstruct
	public void initTimeZone() {
		TimeZone.setDefault(TimeZone.getTimeZone(appTimezone));
	}

	public static void main(String[] args) {
		String tz = System.getenv("APP_TIMEZONE");
		if (tz == null || tz.isBlank()) {
			tz = System.getenv("TZ");
		}
		if (tz == null || tz.isBlank()) {
			tz = "America/Bogota";
		}
		TimeZone.setDefault(TimeZone.getTimeZone(tz));
		SpringApplication.run(Rskitchen5Application.class, args);
	}

}
