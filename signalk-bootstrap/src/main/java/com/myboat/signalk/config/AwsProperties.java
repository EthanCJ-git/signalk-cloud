package com.myboat.signalk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws")
public class AwsProperties {

    private String region = "us-east-1";
    private IotProperties iot = new IotProperties();
    private TimestreamProperties timestream = new TimestreamProperties();
    private DynamoDbProperties dynamodb = new DynamoDbProperties();
    private CognitoProperties cognito = new CognitoProperties();

    // Getters and setters

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public IotProperties getIot() { return iot; }
    public void setIot(IotProperties iot) { this.iot = iot; }

    public TimestreamProperties getTimestream() { return timestream; }
    public void setTimestream(TimestreamProperties timestream) { this.timestream = timestream; }

    public DynamoDbProperties getDynamodb() { return dynamodb; }
    public void setDynamodb(DynamoDbProperties dynamodb) { this.dynamodb = dynamodb; }

    public CognitoProperties getCognito() { return cognito; }
    public void setCognito(CognitoProperties cognito) { this.cognito = cognito; }

    public static class IotProperties {
        private String endpoint;
        private String thingTypeName;
        private String boatPolicyName;
        private String rootCaPath;
        private MqttProperties mqtt = new MqttProperties();

        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

        public String getThingTypeName() { return thingTypeName; }
        public void setThingTypeName(String thingTypeName) { this.thingTypeName = thingTypeName; }

        public String getBoatPolicyName() { return boatPolicyName; }
        public void setBoatPolicyName(String boatPolicyName) { this.boatPolicyName = boatPolicyName; }

        public String getRootCaPath() { return rootCaPath; }
        public void setRootCaPath(String rootCaPath) { this.rootCaPath = rootCaPath; }

        public MqttProperties getMqtt() { return mqtt; }
        public void setMqtt(MqttProperties mqtt) { this.mqtt = mqtt; }

        public static class MqttProperties {
            private String endpoint;
            private String clientId;
            private String certificatePath;
            private String privateKeyPath;

            public String getEndpoint() { return endpoint; }
            public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

            public String getClientId() { return clientId; }
            public void setClientId(String clientId) { this.clientId = clientId; }

            public String getCertificatePath() { return certificatePath; }
            public void setCertificatePath(String certificatePath) { this.certificatePath = certificatePath; }

            public String getPrivateKeyPath() { return privateKeyPath; }
            public void setPrivateKeyPath(String privateKeyPath) { this.privateKeyPath = privateKeyPath; }
        }
    }

    public static class TimestreamProperties {
        private String database;
        private String table;

        public String getDatabase() { return database; }
        public void setDatabase(String database) { this.database = database; }

        public String getTable() { return table; }
        public void setTable(String table) { this.table = table; }
    }

    public static class DynamoDbProperties {
        private String organizationsTable;
        private String organizationMembersTable;
        private String boatsTable;

        public String getOrganizationsTable() { return organizationsTable; }
        public void setOrganizationsTable(String organizationsTable) { this.organizationsTable = organizationsTable; }

        public String getOrganizationMembersTable() { return organizationMembersTable; }
        public void setOrganizationMembersTable(String organizationMembersTable) { this.organizationMembersTable = organizationMembersTable; }

        public String getBoatsTable() { return boatsTable; }
        public void setBoatsTable(String boatsTable) { this.boatsTable = boatsTable; }
    }

    public static class CognitoProperties {
        private String userPoolId;
        private String clientId;
        private String identityPoolId;

        public String getUserPoolId() { return userPoolId; }
        public void setUserPoolId(String userPoolId) { this.userPoolId = userPoolId; }

        public String getClientId() { return clientId; }
        public void setClientId(String clientId) { this.clientId = clientId; }

        public String getIdentityPoolId() { return identityPoolId; }
        public void setIdentityPoolId(String identityPoolId) { this.identityPoolId = identityPoolId; }
    }
}
