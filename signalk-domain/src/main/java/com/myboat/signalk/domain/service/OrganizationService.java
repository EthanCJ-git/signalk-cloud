package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.OrganizationNotFoundException;
import com.myboat.signalk.domain.exception.UserLimitExceededException;
import com.myboat.signalk.domain.model.tenant.*;
import com.myboat.signalk.domain.port.outbound.*;

import java.util.List;

public class OrganizationService {

    private final Logger log;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final BillingProvider billingProvider;

    public OrganizationService(
            LoggerFactory loggerFactory,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            BillingProvider billingProvider) {
        this.log = loggerFactory.getLogger(OrganizationService.class);
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.billingProvider = billingProvider;
    }

    public Organization createOrganization(String name, UserId ownerUserId, String ownerEmail) {
        log.debug("Creating organization '{}' for user {}", name, ownerUserId);

        TenantId tenantId = TenantId.generate();
        Organization organization = new Organization(tenantId, name, ownerUserId, billingProvider.initialTier());

        String billingCustomerId = billingProvider.createCustomer(ownerEmail, name, tenantId.value());
        organization.setBillingCustomerId(billingCustomerId);

        organizationRepository.save(organization);

        OrganizationMember ownerMember = new OrganizationMember(
                tenantId, ownerUserId, ownerEmail, MemberRole.OWNER);
        memberRepository.save(ownerMember);

        log.info("Created organization {} with owner {}", tenantId, ownerUserId);
        return organization;
    }

    public Organization getOrganization(TenantId tenantId) {
        return organizationRepository.findById(tenantId)
                .orElseThrow(() -> new OrganizationNotFoundException(tenantId));
    }

    public Organization getOrganizationForUser(UserId userId) {
        return organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new OrganizationNotFoundException(TenantId.of("unknown")));
    }

    public List<OrganizationMember> getMembers(TenantId tenantId) {
        return memberRepository.findByTenantId(tenantId);
    }

    public void addMember(TenantId tenantId, UserId userId, String email, MemberRole role) {
        log.debug("Adding member {} to organization {} with role {}", userId, tenantId, role);

        Organization org = getOrganization(tenantId);

        int currentCount = memberRepository.countByTenantId(tenantId);
        if (!org.canAddUser(currentCount)) {
            log.warn("User limit exceeded for organization {}", tenantId);
            throw new UserLimitExceededException(org.tier());
        }

        OrganizationMember member = new OrganizationMember(tenantId, userId, email, role);
        memberRepository.save(member);

        log.info("Added member {} to organization {}", userId, tenantId);
    }

    public void removeMember(TenantId tenantId, UserId userId) {
        log.debug("Removing member {} from organization {}", userId, tenantId);
        memberRepository.delete(tenantId, userId);
        log.info("Removed member {} from organization {}", userId, tenantId);
    }
}
