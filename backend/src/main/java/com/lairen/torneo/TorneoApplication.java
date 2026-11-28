package com.lairen.torneo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TorneoApplication {

	public static void main(String[] args) {
		SpringApplication.run(TorneoApplication.class, args);
	}

}
