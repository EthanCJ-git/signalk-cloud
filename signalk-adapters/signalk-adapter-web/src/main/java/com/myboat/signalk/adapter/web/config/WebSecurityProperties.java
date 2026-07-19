package com.myboat.signalk.adapter.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reads the same aws.region / aws.cognito.* keys AwsProperties (signalk-bootstrap) reads.
 * Duplicated rather than shared because signalk-adapter-web must not depend on
 * signalk-bootstrap (dependency direction runs bootstrap -> adapters, not the reverse).
 */
@ConfigurationProperties(prefix = "aws")
public class WebSecurityProperties {

    private String region = "us-east-1";
    private Cognito cognito = new Cognito();

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public Cognito getCognito() { return cognito; }
    public void setCognito(Cognito cognito) { this.cognito = cognito; }

    public static class Cognito {
        private String userPoolId;
        private String clientId;

        public String getUserPoolId() { return userPoolId; }
        public void setUserPoolId(String userPoolId) { this.userPoolId = userPoolId; }

        public String getClientId() { return clientId; }
        public void setClientId(String clientId) { this.clientId = clientId; }
    }
}
