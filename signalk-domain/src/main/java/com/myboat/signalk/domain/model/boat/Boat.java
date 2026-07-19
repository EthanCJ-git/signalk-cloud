package com.myboat.signalk.domain.model.boat;

import com.myboat.signalk.domain.model.tenant.TenantId;

import java.time.Instant;
import java.util.Objects;

public class Boat {
    private final BoatId id;
    private final TenantId tenantId;
    private String name;
    private String serialNumber;
    private ProvisioningStatus provisioningStatus;
    private String iotThingName;
    private String iotCertificateArn;
    private final Instant createdAt;
    private Instant lastConnectedAt;

    public Boat(BoatId id, TenantId tenantId, String name, String serialNumber) {
        this.id = Objects.requireNonNull(id);
        this.tenantId = Objects.requireNonNull(tenantId);
        this.name = Objects.requireNonNull(name);
        this.serialNumber = serialNumber;
        this.provisioningStatus = ProvisioningStatus.PENDING;
        this.createdAt = Instant.now();
    }

    // Reconstitution constructor
    public Boat(
            BoatId id,
            TenantId tenantId,
            String name,
            String serialNumber,
            ProvisioningStatus provisioningStatus,
            String iotThingName,
            String iotCertificateArn,
            Instant createdAt,
            Instant lastConnectedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.name = name;
        this.serialNumber = serialNumber;
        this.provisioningStatus = provisioningStatus;
        this.iotThingName = iotThingName;
        this.iotCertificateArn = iotCertificateArn;
        this.createdAt = createdAt;
        this.lastConnectedAt = lastConnectedAt;
    }

    public void markProvisioned(String iotThingName, String iotCertificateArn) {
        this.iotThingName = iotThingName;
        this.iotCertificateArn = iotCertificateArn;
        this.provisioningStatus = ProvisioningStatus.PROVISIONED;
    }

    public void markProvisioningFailed() {
        this.provisioningStatus = ProvisioningStatus.FAILED;
    }

    public void recordConnection() {
        this.lastConnectedAt = Instant.now();
    }

    public boolean isProvisioned() {
        return provisioningStatus == ProvisioningStatus.PROVISIONED;
    }

    // Getters
    public BoatId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public String name() { return name; }
    public String serialNumber() { return serialNumber; }
    public ProvisioningStatus provisioningStatus() { return provisioningStatus; }
    public String iotThingName() { return iotThingName; }
    public String iotCertificateArn() { return iotCertificateArn; }
    public Instant createdAt() { return createdAt; }
    public Instant lastConnectedAt() { return lastConnectedAt; }
}
