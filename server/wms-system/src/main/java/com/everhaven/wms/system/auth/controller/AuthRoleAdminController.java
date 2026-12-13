package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.CreateRole;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.PermissionView;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.SetRoleEnabled;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.UpdateRole;
import com.everhaven.wms.system.auth.service.AuthRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理全局角色定义与账号授予的 HTTP 入口，操作者取自当前认证身份。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/admin")
public class AuthRoleAdminController {

    private static final String CAN_READ = "@authGlobalAuthorization.hasPermission(authentication, 'auth:role:read')";
    private static final String CAN_CREATE = "@authGlobalAuthorization.hasPermission(authentication, 'auth:role:create')";
    private static final String CAN_UPDATE = "@authGlobalAuthorization.hasPermission(authentication, 'auth:role:update')";
    private static final String CAN_GRANT = "@authGlobalAuthorization.hasPermission(authentication, 'auth:role:grant')";

    private final AuthRoleService roles;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    @GetMapping("/roles")
    @PreAuthorize(CAN_READ)
    public Result<List<RoleView>> listRoles() {
        return Result.success(roles.listRoles());
    }

    @GetMapping("/permissions")
    @PreAuthorize(CAN_READ)
    public Result<List<PermissionView>> listPermissions(
            @RequestParam(name = "assignableOnly", defaultValue = "true") boolean assignableOnly) {
        return Result.success(roles.listPermissions(assignableOnly));
    }

    @GetMapping("/roles/{roleId}")
    @PreAuthorize(CAN_READ)
    public Result<RoleDetail> getRole(@PathVariable("roleId") Long roleId) {
        return Result.success(roles.get(roleId));
    }

    @PutMapping("/roles/{roleId}")
    @PreAuthorize(CAN_UPDATE)
    public Result<RoleDetail> updateRole(@PathVariable("roleId") Long roleId,
                                         @RequestBody UpdateRole request) {
        return Result.success(roles.update(
                roleId, request.name(), request.permissionCodes(), request.version(), Long.toString(currentUser.require().userId())));
    }

    @PutMapping("/roles/{roleId}/enabled")
    @PreAuthorize(CAN_UPDATE)
    public Result<RoleDetail> setRoleEnabled(@PathVariable("roleId") Long roleId,
                                            @RequestBody SetRoleEnabled request) {
        return Result.success(roles.setEnabled(roleId, request.enabled(), request.version(), Long.toString(currentUser.require().userId())));
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_CREATE)
    public Result<RoleView> create(@RequestBody CreateRole request) {
        return Result.success(roles.create(
                request.code(), request.name(), request.permissionCodes(), Long.toString(currentUser.require().userId())));
    }

    @GetMapping("/users/{userId}/roles")
    @PreAuthorize(CAN_READ)
    public Result<List<RoleView>> listUserRoles(@PathVariable("userId") Long userId) {
        return Result.success(roles.listUserRoles(userId));
    }

    @GetMapping("/users/{userId}/effective-permissions")
    @PreAuthorize(CAN_READ)
    public Result<List<String>> listEffectivePermissions(@PathVariable("userId") Long userId) {
        return Result.success(roles.listUserEffectivePermissions(userId));
    }

    @PutMapping("/users/{userId}/roles/{roleId}")
    @PreAuthorize(CAN_GRANT)
    public Result<Void> grant(
            @PathVariable("userId") Long userId, @PathVariable("roleId") Long roleId) {
        roles.grant(userId, roleId, Long.toString(currentUser.require().userId()));
        return Result.success();
    }

    @DeleteMapping("/users/{userId}/roles/{roleId}")
    @PreAuthorize(CAN_GRANT)
    public Result<Void> revoke(
            @PathVariable("userId") Long userId, @PathVariable("roleId") Long roleId) {
        roles.revoke(userId, roleId, Long.toString(currentUser.require().userId()));
        return Result.success();
    }
}
