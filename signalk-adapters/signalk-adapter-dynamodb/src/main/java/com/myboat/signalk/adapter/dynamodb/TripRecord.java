package com.myboat.signalk.adapter.dynamodb;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.*;

@DynamoDbBean
public class TripRecord {

    private String tripId;
    private String boatId;
    private String tenantId;
    private String status;
    private String startedAt;
    private String endedAt;

    @DynamoDbPartitionKey
    public String getTripId() { return tripId; }
    public void setTripId(String tripId) { this.tripId = tripId; }

    @DynamoDbSecondaryPartitionKey(indexNames = "BoatIndex")
    public String getBoatId() { return boatId; }
    public void setBoatId(String boatId) { this.boatId = boatId; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStartedAt() { return startedAt; }
    public void setStartedAt(String startedAt) { this.startedAt = startedAt; }

    public String getEndedAt() { return endedAt; }
    public void setEndedAt(String endedAt) { this.endedAt = endedAt; }
}
