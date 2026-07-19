package com.myboat.signalk.adapter.dynamodb;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.*;

@DynamoDbBean
public class BoatRecord {

    private String boatId;
    private String tenantId;
    private String name;
    private String serialNumber;
    private String provisioningStatus;
    private String iotThingName;
    private String iotCertificateArn;
    private String createdAt;
    private String lastConnectedAt;

    @DynamoDbPartitionKey
    public String getBoatId() { return boatId; }
    public void setBoatId(String boatId) { this.boatId = boatId; }

    @DynamoDbSecondaryPartitionKey(indexNames = "TenantIndex")
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public String getProvisioningStatus() { return provisioningStatus; }
    public void setProvisioningStatus(String provisioningStatus) { this.provisioningStatus = provisioningStatus; }

    @DynamoDbSecondaryPartitionKey(indexNames = "ThingNameIndex")
    public String getIotThingName() { return iotThingName; }
    public void setIotThingName(String iotThingName) { this.iotThingName = iotThingName; }

    public String getIotCertificateArn() { return iotCertificateArn; }
    public void setIotCertificateArn(String iotCertificateArn) { this.iotCertificateArn = iotCertificateArn; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getLastConnectedAt() { return lastConnectedAt; }
    public void setLastConnectedAt(String lastConnectedAt) { this.lastConnectedAt = lastConnectedAt; }
}
