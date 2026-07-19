package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.FeatureNotAvailableException;
import com.myboat.signalk.domain.exception.UnauthorizedAccessException;
import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.Feature;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.OrganizationMember;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class AuthorizationService {

    private final Logger log;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final BoatRepository boatRepository;

    public AuthorizationService(
            LoggerFactory loggerFactory,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            BoatRepository boatRepository) {
        this.log = loggerFactory.getLogger(AuthorizationService.class);
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.boatRepository = boatRepository;
    }

    public void requireBoatAccess(UserId userId, BoatId boatId) {
        if (!canAccessBoat(userId, boatId)) {
            log.warn("Unauthorized access attempt: user {} tried to access boat {}", userId, boatId);
            throw new UnauthorizedAccessException("User " + userId + " cannot access boat " + boatId);
        }
    }

    public boolean canAccessBoat(UserId userId, BoatId boatId) {
        Set<BoatId> accessibleBoats = getAccessibleBoats(userId);
        return accessibleBoats.contains(boatId);
    }

    public Set<BoatId> getAccessibleBoats(UserId userId) {
        List<OrganizationMember> memberships = memberRepository.findByUserId(userId);

        return memberships.stream()
                .flatMap(membership -> {
                    Organization org = organizationRepository.findById(membership.tenantId()).orElse(null);
                    if (org == null || !org.isActive()) {
                        return java.util.stream.Stream.empty();
                    }

                    List<Boat> boats = boatRepository.findByTenantId(membership.tenantId());

                    int maxBoats = org.tier().maxBoats();
                    return boats.stream()
                            .limit(maxBoats)
                            .map(Boat::id);
                })
                .collect(Collectors.toSet());
    }

    public void requireFeature(UserId userId, Feature feature) {
        Organization org = organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new UnauthorizedAccessException("No organization found for user"));

        if (!org.hasFeature(feature)) {
            log.warn("Feature access denied: user {} tried to access {} on tier {}",
                    userId, feature, org.tier());
            throw new FeatureNotAvailableException(feature, org.tier());
        }
    }

    public boolean hasFeature(UserId userId, Feature feature) {
        return organizationRepository.findByUserId(userId)
                .map(org -> org.hasFeature(feature))
                .orElse(false);
    }

    public void requireCanManageBoats(UserId userId, TenantId tenantId) {
        OrganizationMember member = requireMembership(userId, tenantId);
        if (!member.canManageBoats()) {
            log.warn("Unauthorized boat management attempt: user {} (role {}) in tenant {}",
                    userId, member.role(), tenantId);
            throw new UnauthorizedAccessException(
                    "User " + userId + " cannot manage boats for organization " + tenantId);
        }
    }

    public void requireCanManageBilling(UserId userId) {
        Organization org = organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new UnauthorizedAccessException("No organization found for user " + userId));

        OrganizationMember member = requireMembership(userId, org.id());
        if (!member.canManageBilling()) {
            log.warn("Unauthorized billing management attempt: user {} (role {}) in tenant {}",
                    userId, member.role(), org.id());
            throw new UnauthorizedAccessException(
                    "User " + userId + " cannot manage billing for organization " + org.id());
        }
    }

    private OrganizationMember requireMembership(UserId userId, TenantId tenantId) {
        return memberRepository.findByTenantIdAndUserId(tenantId, userId)
                .orElseThrow(() -> new UnauthorizedAccessException(
                        "User " + userId + " is not a member of organization " + tenantId));
    }
}
