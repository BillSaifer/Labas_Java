package org.example;

import org.springframework.boot.SpringApplication;

public class MainApp{

    public static void main(String[] args) {
        SpringApplication.run(SpringApp.class, args);

        System.out.println("=========================================");
        System.out.println(" Server started on http://localhost:8080 ");
        System.out.println("=========================================");
    }
}