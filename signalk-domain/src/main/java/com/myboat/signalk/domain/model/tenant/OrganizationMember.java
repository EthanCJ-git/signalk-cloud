package com.myboat.signalk.domain.model.tenant;

import java.time.Instant;

public class OrganizationMember {
    private final TenantId tenantId;
    private final UserId userId;
    private final String email;
    private MemberRole role;
    private final Instant joinedAt;

    public OrganizationMember(TenantId tenantId, UserId userId, String email, MemberRole role) {
        this.tenantId = tenantId;
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.joinedAt = Instant.now();
    }

    public OrganizationMember(
            TenantId tenantId,
            UserId userId,
            String email,
            MemberRole role,
            Instant joinedAt) {
        this.tenantId = tenantId;
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.joinedAt = joinedAt;
    }

    public boolean canManageBoats() {
        return role == MemberRole.OWNER || role == MemberRole.ADMIN;
    }

    public boolean canInviteMembers() {
        return role == MemberRole.OWNER || role == MemberRole.ADMIN;
    }

    public boolean canManageBilling() {
        return role == MemberRole.OWNER;
    }

    public TenantId tenantId() { return tenantId; }
    public UserId userId() { return userId; }
    public String email() { return email; }
    public MemberRole role() { return role; }
    public Instant joinedAt() { return joinedAt; }
}
