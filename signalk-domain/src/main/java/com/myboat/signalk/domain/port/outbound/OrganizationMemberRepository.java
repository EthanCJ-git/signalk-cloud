package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.tenant.OrganizationMember;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;

import java.util.List;
import java.util.Optional;

public interface OrganizationMemberRepository {
    void save(OrganizationMember member);
    Optional<OrganizationMember> findByTenantIdAndUserId(TenantId tenantId, UserId userId);
    List<OrganizationMember> findByTenantId(TenantId tenantId);
    List<OrganizationMember> findByUserId(UserId userId);
    int countByTenantId(TenantId tenantId);
    void delete(TenantId tenantId, UserId userId);
}
