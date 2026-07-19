package com.myboat.signalk.adapter.mqtt.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.crt.mqtt.MqttClientConnection;
import software.amazon.awssdk.crt.mqtt.MqttClientConnectionEvents;
import software.amazon.awssdk.iot.AwsIotMqttConnectionBuilder;

@Configuration
@ConfigurationProperties(prefix = "aws.iot.mqtt")
public class MqttConfig {

    private String endpoint;
    private String clientId;
    private String certificatePath;
    private String privateKeyPath;

    @Bean
    public MqttClientConnection mqttClientConnection() {
        MqttClientConnectionEvents callbacks = new MqttClientConnectionEvents() {
            @Override
            public void onConnectionInterrupted(int errorCode) {
                // Handle disconnection
            }

            @Override
            public void onConnectionResumed(boolean sessionPresent) {
                // Handle reconnection
            }
        };

        try (AwsIotMqttConnectionBuilder builder = AwsIotMqttConnectionBuilder
                .newMtlsBuilderFromPath(certificatePath, privateKeyPath)) {

            MqttClientConnection connection = builder
                    .withEndpoint(endpoint)
                    .withClientId(clientId)
                    .withConnectionEventCallbacks(callbacks)
                    .withCleanSession(true)
                    .build();

            connection.connect().get();
            return connection;
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to AWS IoT", e);
        }
    }

    // Getters and setters
    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getCertificatePath() { return certificatePath; }
    public void setCertificatePath(String certificatePath) { this.certificatePath = certificatePath; }
    public String getPrivateKeyPath() { return privateKeyPath; }
    public void setPrivateKeyPath(String privateKeyPath) { this.privateKeyPath = privateKeyPath; }
}
