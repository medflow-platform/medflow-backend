package com.medflow.hospitalservice.security;

public final class AdminAuthorization {

    private AdminAuthorization() {
    }

    // used in @PreAuthorize annotations to restrict access
    public static final String ADMIN_ROLES = "hasAnyRole('STAFF_ADMIN','HOSPITAL')";
}
