package com.myboat.signalk.adapter.timestream.config;

import com.myboat.signalk.adapter.timestream.TimestreamConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.timestreamquery.TimestreamQueryClient;
import software.amazon.awssdk.services.timestreamwrite.TimestreamWriteClient;

@Configuration
@EnableConfigurationProperties(TimestreamConfig.class)
public class TimestreamClientConfig {

    @Bean
    public TimestreamWriteClient timestreamWriteClient() {
        return TimestreamWriteClient.create();
    }

    @Bean
    public TimestreamQueryClient timestreamQueryClient() {
        return TimestreamQueryClient.create();
    }
}
