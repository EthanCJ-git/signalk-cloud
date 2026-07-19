package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.UnauthorizedAccessException;
import com.myboat.signalk.domain.model.tenant.MemberRole;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.OrganizationMember;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.BoatRepository;
import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;
import com.myboat.signalk.domain.port.outbound.OrganizationMemberRepository;
import com.myboat.signalk.domain.port.outbound.OrganizationRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthorizationServiceTest {

    private final OrganizationRepository organizationRepository = mock(OrganizationRepository.class);
    private final OrganizationMemberRepository memberRepository = mock(OrganizationMemberRepository.class);
    private final BoatRepository boatRepository = mock(BoatRepository.class);
    private AuthorizationService service;

    private final TenantId tenantId = TenantId.of("tenant-1");
    private final UserId userId = UserId.of("user-1");

    @BeforeEach
    void setUp() {
        LoggerFactory loggerFactory = mock(LoggerFactory.class);
        when(loggerFactory.getLogger(any(Class.class))).thenReturn(mock(Logger.class));
        service = new AuthorizationService(loggerFactory, organizationRepository, memberRepository, boatRepository);
    }

    @ParameterizedTest
    @EnumSource(value = MemberRole.class, names = {"OWNER", "ADMIN"})
    void ownersAndAdminsCanManageBoats(MemberRole role) {
        when(memberRepository.findByTenantIdAndUserId(tenantId, userId))
                .thenReturn(Optional.of(member(role)));

        assertThatCode(() -> service.requireCanManageBoats(userId, tenantId)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = MemberRole.class, names = {"MEMBER", "VIEWER"})
    void membersAndViewersCannotManageBoats(MemberRole role) {
        when(memberRepository.findByTenantIdAndUserId(tenantId, userId))
                .thenReturn(Optional.of(member(role)));

        assertThatThrownBy(() -> service.requireCanManageBoats(userId, tenantId))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void nonMemberCannotManageBoats() {
        when(memberRepository.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireCanManageBoats(userId, tenantId))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void ownerCanManageBilling() {
        Organization org = new Organization(tenantId, "Acme Sailing", userId);
        when(organizationRepository.findByUserId(userId)).thenReturn(Optional.of(org));
        when(memberRepository.findByTenantIdAndUserId(tenantId, userId))
                .thenReturn(Optional.of(member(MemberRole.OWNER)));

        assertThatCode(() -> service.requireCanManageBilling(userId)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = MemberRole.class, names = {"ADMIN", "MEMBER", "VIEWER"})
    void nonOwnersCannotManageBilling(MemberRole role) {
        Organization org = new Organization(tenantId, "Acme Sailing", userId);
        when(organizationRepository.findByUserId(userId)).thenReturn(Optional.of(org));
        when(memberRepository.findByTenantIdAndUserId(tenantId, userId))
                .thenReturn(Optional.of(member(role)));

        assertThatThrownBy(() -> service.requireCanManageBilling(userId))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    void userWithNoOrganizationCannotManageBilling() {
        when(organizationRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireCanManageBilling(userId))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    private OrganizationMember member(MemberRole role) {
        return new OrganizationMember(tenantId, userId, "sailor@example.com", role);
    }
}
