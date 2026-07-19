package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.tenant.TenantId;

public class OrganizationNotFoundException extends DomainException {
    public OrganizationNotFoundException(TenantId tenantId) {
        super("Organization not found: " + tenantId);
    }
}
