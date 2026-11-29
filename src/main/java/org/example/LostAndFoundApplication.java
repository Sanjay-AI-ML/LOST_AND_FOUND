package org.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LostAndFoundApplication {

    public static void main(String[] args) {
        SpringApplication.run(LostAndFoundApplication.class, args);
        System.out.println("\n=======================================================");
        System.out.println("  Lost and Found Portal is running!");
        System.out.println("  Access the website at: http://localhost:8080");
        System.out.println("=======================================================\n");
    }
}
