package com.tshh.auth.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ApiPermissionRegistryTest {

    @Test
    void mapsBusinessOperationsToPermissionCodes() {
        assertEquals("course.members.manage",
                ApiPermissionRegistry.permissionFor("DELETE", "/courses/42/members/7"));
        assertEquals("assessment.take",
                ApiPermissionRegistry.permissionFor("POST", "/quizzes/42/attempts"));
        assertEquals("material.preview",
                ApiPermissionRegistry.permissionFor("GET", "/materials/42/preview"));
        assertNull(ApiPermissionRegistry.permissionFor("OPTIONS", "/courses/42/members"));
    }

    @Test
    void rejectsUnregisteredRoutesInsideProtectedBusinessAreasByDefault() {
        assertEquals(ApiPermissionRegistry.UNMAPPED_PERMISSION,
                ApiPermissionRegistry.permissionFor("PATCH", "/courses/42/unregistered-action"));
        assertNull(ApiPermissionRegistry.permissionFor("GET", "/users/me"));
    }
}
