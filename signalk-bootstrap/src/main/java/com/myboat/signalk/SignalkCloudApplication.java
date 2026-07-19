package com.myboat.signalk;

import com.myboat.signalk.domain.service.TrueWindCalculator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.myboat.signalk")
@EnableScheduling
@ConfigurationPropertiesScan(basePackages = "com.myboat.signalk")
public class SignalkCloudApplication {

    public static void main(String[] args) {
        SpringApplication.run(SignalkCloudApplication.class, args);
    }

    @Bean
    public TrueWindCalculator trueWindCalculator() {
        return new TrueWindCalculator();
    }
}
