package com.tshh.auth.entity.dto;

import java.util.List;

public final class RoleDtos {
    private RoleDtos() {}

    public record Role(String id, String code, String name) {}
    public record Permission(String id, String code, String name, String type, String parentId) {}
    public record PermissionIds(List<String> permissionIds) {}
    public record RoleIds(List<String> roleIds) {}

}
