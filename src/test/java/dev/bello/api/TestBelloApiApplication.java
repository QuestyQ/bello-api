package dev.bello.api;

import org.springframework.boot.SpringApplication;

public class TestBelloApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(BelloApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
