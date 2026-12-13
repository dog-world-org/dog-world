package org.dogworld;

import org.dogworld.config.SettingsTool;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// The excluded auto-configuration would create a throwaway user and log its password.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class DogWorldApplication {

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("settings")) {
            SettingsTool.run(args);
            return;
        }
        SpringApplication.run(DogWorldApplication.class, args);
    }
}
