package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;

import java.util.Optional;

public interface OrganizationRepository {
    void save(Organization organization);
    Optional<Organization> findById(TenantId id);
    Optional<Organization> findByBillingCustomerId(String billingCustomerId);
    Optional<Organization> findByUserId(UserId userId);
    void delete(TenantId id);
}
