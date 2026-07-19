package com.myboat.signalk.adapter.dynamodb;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.*;

@DynamoDbBean
public class OrganizationRecord {

    private String tenantId;
    private String name;
    private String ownerUserId;
    private String createdAt;
    private String tier;
    private String status;
    private String billingCustomerId;
    private String billingSubscriptionId;
    private String currentPeriodStart;
    private String currentPeriodEnd;
    private String cancelAt;

    @DynamoDbPartitionKey
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @DynamoDbSecondaryPartitionKey(indexNames = "BillingCustomerIndex")
    public String getBillingCustomerId() { return billingCustomerId; }
    public void setBillingCustomerId(String billingCustomerId) { this.billingCustomerId = billingCustomerId; }

    public String getBillingSubscriptionId() { return billingSubscriptionId; }
    public void setBillingSubscriptionId(String billingSubscriptionId) { this.billingSubscriptionId = billingSubscriptionId; }

    public String getCurrentPeriodStart() { return currentPeriodStart; }
    public void setCurrentPeriodStart(String currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; }

    public String getCurrentPeriodEnd() { return currentPeriodEnd; }
    public void setCurrentPeriodEnd(String currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; }

    public String getCancelAt() { return cancelAt; }
    public void setCancelAt(String cancelAt) { this.cancelAt = cancelAt; }
}
