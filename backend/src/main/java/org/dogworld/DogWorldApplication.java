package org.dogworld;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// The excluded auto-configuration would create a throwaway user and log its password.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class DogWorldApplication {

    public static void main(String[] args) {
        SpringApplication.run(DogWorldApplication.class, args);
    }
}
