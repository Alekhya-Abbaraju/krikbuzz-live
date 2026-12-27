package com.krikbuzz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
public class KrikbuzzApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(KrikbuzzApiApplication.class, args);
    }
}
