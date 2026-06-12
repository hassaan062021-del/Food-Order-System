package com.restaurant.pos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FoodOrderSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(FoodOrderSystemApplication.class, args);
    }
}
