package com.myboat.signalk.adapter.iot;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws.iot")
public class IotConfig {

    private String endpoint;
    private String thingTypeName = "SignalKBoat";
    private String boatPolicyName = "SignalKBoatPolicy";
    private String rootCaPem;

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getThingTypeName() { return thingTypeName; }
    public void setThingTypeName(String thingTypeName) { this.thingTypeName = thingTypeName; }

    public String getBoatPolicyName() { return boatPolicyName; }
    public void setBoatPolicyName(String boatPolicyName) { this.boatPolicyName = boatPolicyName; }

    public String getRootCaPem() { return rootCaPem; }
    public void setRootCaPem(String rootCaPem) { this.rootCaPem = rootCaPem; }

    public String getIotEndpoint() { return endpoint; }
}
