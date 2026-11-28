package com.lairen.torneo;

import org.springframework.boot.SpringApplication;

public class TestTorneoApplication {

	public static void main(String[] args) {
		SpringApplication.from(TorneoApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
