package com.example.wechat.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppRolesTest {

    @Test
    void legacyAdminRolesRemainCompatible() {
        assertEquals(AppRoles.ADMIN, AppRoles.normalize("manage"));
        assertEquals(AppRoles.ADMIN, AppRoles.normalize("SUPER"));
        assertTrue(AppRoles.canLoginToManagement("manage"));
    }

    @Test
    void onlyThreeRolesCanBeAssigned() {
        assertTrue(AppRoles.isAssignable("water"));
        assertTrue(AppRoles.isAssignable("operator"));
        assertTrue(AppRoles.isAssignable("admin"));
        assertFalse(AppRoles.isAssignable("normal"));
        assertFalse(AppRoles.isAssignable(null));
    }

    @Test
    void blockedAccountKeepsItsAssignedRoleButCannotLogin() {
        String permission = AppRoles.storedPermission(AppRoles.OPERATOR, false);

        assertTrue(AppRoles.isBlocked(permission));
        assertEquals(AppRoles.OPERATOR, AppRoles.assignedRole(permission));
        assertFalse(AppRoles.canLoginToManagement(permission));
        assertEquals(AppRoles.OPERATOR, AppRoles.storedPermission(AppRoles.OPERATOR, true));
    }
}
