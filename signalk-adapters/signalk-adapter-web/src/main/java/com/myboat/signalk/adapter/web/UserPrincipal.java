package com.myboat.signalk.adapter.web;

public record UserPrincipal(
        String userId,
        String tenantId,
        String email
) {}
