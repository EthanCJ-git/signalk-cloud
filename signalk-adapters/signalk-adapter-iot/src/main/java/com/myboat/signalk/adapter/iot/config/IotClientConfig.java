package com.myboat.signalk.adapter.iot.config;

import com.myboat.signalk.adapter.iot.IotConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.iot.IotClient;

@Configuration
@EnableConfigurationProperties(IotConfig.class)
public class IotClientConfig {

    @Bean
    public IotClient iotClient() {
        return IotClient.create();
    }
}
