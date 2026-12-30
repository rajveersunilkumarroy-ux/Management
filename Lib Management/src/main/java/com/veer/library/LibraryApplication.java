package com.veer.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starting point of the app.
 * @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan.
 * It scans this package and all sub-packages, finds our @RestController, @Service and
 * @Repository classes, creates their objects (beans) and connects them together.
 */
@SpringBootApplication
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
