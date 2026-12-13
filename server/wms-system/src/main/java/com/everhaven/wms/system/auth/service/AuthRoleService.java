package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.model.AuthAuditActor;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.PermissionView;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail;
import com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.entity.AuthPermissionEntity;
import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import com.everhaven.wms.system.auth.entity.AuthRolePermissionEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRoleRepository;
import com.everhaven.wms.system.auth.repository.AuthPermissionRepository;
import com.everhaven.wms.system.auth.repository.AuthRolePermissionRepository;
import com.everhaven.wms.system.auth.repository.AuthRoleRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.ACCOUNT_NOT_FOUND;
import static com.everhaven.wms.system.auth.error.AuthRoleErrorCode.ACCOUNT_DISABLED;
import static com.everhaven.wms.system.auth.error.AuthRoleErrorCode.INVALID_ROLE_INPUT;
import static com.everhaven.wms.system.auth.error.AuthRoleErrorCode.PERMISSION_NOT_ASSIGNABLE;
import static com.everhaven.wms.system.auth.error.AuthRoleErrorCode.ROLE_DISABLED;
import static com.everhaven.wms.system.auth.error.AuthRoleErrorCode.ROLE_NOT_API_MANAGED;
import static com.everhaven.wms.system.auth.error.AuthRoleErrorCode.ROLE_NOT_FOUND;

/**
 * 管理全局角色定义与授予，并在相应的变更事务中写入安全审计。
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthRoleService {

    private final AuthRoleRepository roles;
    private final AuthAdministratorGuard administratorGuard;
    private final AuthUserRoleRepository assignments;
    private final AuthPermissionRepository permissions;
    private final AuthRolePermissionRepository rolePermissions;
    private final AuthUserRepository users;
    private final AuthAuditEventRepository audit;

    public List<RoleView> listRoles() {
        return roles.findByScopeOrderByCode(AuthRoleEntity.GLOBAL).stream().map(AuthRoleService::view).toList();
    }

    public List<PermissionView> listPermissions(boolean assignableOnly) {
        return permissions.findGlobalPermissions(assignableOnly).stream()
                .map(permission -> new PermissionView(
                        permission.getCode(), permission.getName(), permission.isApiAssignable()))
                .toList();
    }

    public RoleDetail get(Long roleId) {
        var role = roles.findByIdAndScope(roleId, AuthRoleEntity.GLOBAL)
                .orElseThrow(() -> new WmsException(ROLE_NOT_FOUND));
        return detail(role, rolePermissions.findPermissionCodes(roleId));
    }

    public List<RoleView> listUserRoles(Long userId) {
        if (!users.existsById(userId)) {
            throw new WmsException(ACCOUNT_NOT_FOUND);
        }
        return assignments.findGlobalRoles(userId).stream().map(AuthRoleService::view).toList();
    }

    @Transactional
    public RoleView create(String code, String name, Set<String> permissionCodes, String actor) {
        String normalizedCode = code == null ? "" : code.strip().toUpperCase(Locale.ROOT);
        if (!normalizedCode.matches("[A-Z][A-Z0-9_]{0,63}")
                || permissionCodes == null || permissionCodes.isEmpty()) {
            throw new WmsException(INVALID_ROLE_INPUT);
        }
        String normalizedName = validateDefinition(name, permissionCodes);
        var now = OffsetDateTime.now(ZoneOffset.UTC);
        var role = roles.save(AuthRoleEntity.createManagedGlobal(normalizedCode, normalizedName));
        replacePermissions(role.getId(), permissionCodes);
        audit.save(AuthAuditEventEntity.roleSuccess("ROLE_CREATED", role.getId(), AuthAuditActor.current(actor), now));
        return view(role);
    }

    @Transactional
    public RoleDetail update(Long roleId, String name, Set<String> permissionCodes, String actor) {
        String normalizedName = validateDefinition(name, permissionCodes);
        boolean hadAdministrator = administratorGuard.lockAndHasAdministrator();
        var role = lockManagedRole(roleId);
        var previousCodes = rolePermissions.findPermissionCodes(roleId);
        boolean permissionsChanged = !Set.copyOf(previousCodes).equals(permissionCodes);
        if (!permissionsChanged && role.getName().equals(normalizedName)) {
            return detail(role, previousCodes);
        }

        var now = OffsetDateTime.now(ZoneOffset.UTC);
        role.rename(normalizedName);
        if (permissionsChanged) {
            role.markPermissionsChanged(now);
            replacePermissions(roleId, permissionCodes);
            administratorGuard.requirePreserved(hadAdministrator);
        }
        var added = permissionCodes.stream().filter(code -> !previousCodes.contains(code)).sorted().toList();
        var removed = previousCodes.stream().filter(code -> !permissionCodes.contains(code)).sorted().toList();
        audit.save(AuthAuditEventEntity.roleUpdated(roleId, AuthAuditActor.current(actor), now, added, removed));
        return detail(role, permissionsChanged ? permissionCodes.stream().sorted().toList() : previousCodes);
    }

    @Transactional
    public RoleDetail setEnabled(Long roleId, Boolean enabled, String actor) {
        if (enabled == null) {
            throw new WmsException(INVALID_ROLE_INPUT);
        }
        boolean hadAdministrator = administratorGuard.lockAndHasAdministrator();
        var role = lockManagedRole(roleId);
        if (role.isEnabled() != enabled) {
            if (enabled && !rolePermissions.hasAssignablePermissionSet(roleId, true)) {
                throw new WmsException(PERMISSION_NOT_ASSIGNABLE);
            }
            var now = OffsetDateTime.now(ZoneOffset.UTC);
            role.changeEnabled(enabled);
            administratorGuard.requirePreserved(hadAdministrator);
            String eventType = enabled ? "ROLE_ENABLED" : "ROLE_DISABLED";
            audit.save(AuthAuditEventEntity.roleSuccess(eventType, roleId, AuthAuditActor.current(actor), now));
        }
        return detail(role, rolePermissions.findPermissionCodes(roleId));
    }

    @Transactional
    public void grant(Long userId, Long roleId, String actor) {
        administratorGuard.lock();
        var user = users.findForUpdate(userId).orElseThrow(() -> new WmsException(ACCOUNT_NOT_FOUND));
        if (!user.isEnabled()) {
            throw new WmsException(ACCOUNT_DISABLED);
        }
        var role = lockManagedRole(roleId);
        if (!role.isEnabled()) {
            throw new WmsException(ROLE_DISABLED);
        }
        if (!rolePermissions.hasAssignablePermissionSet(roleId, false)) {
            throw new WmsException(PERMISSION_NOT_ASSIGNABLE);
        }
        if (assignments.grant(userId, roleId, actor) == 1) {
            audit.save(AuthAuditEventEntity.roleAssignmentSuccess("ROLE_GRANTED", userId, roleId,
                    AuthAuditActor.current(actor), OffsetDateTime.now(ZoneOffset.UTC)));
        }
    }

    @Transactional
    public void revoke(Long userId, Long roleId, String actor) {
        boolean hadAdministrator = administratorGuard.lockAndHasAdministrator();
        users.findForUpdate(userId).orElseThrow(() -> new WmsException(ACCOUNT_NOT_FOUND));
        lockManagedRole(roleId);
        if (assignments.revoke(userId, roleId) == 1) {
            administratorGuard.requirePreserved(hadAdministrator);
            audit.save(AuthAuditEventEntity.roleAssignmentSuccess("ROLE_REVOKED", userId, roleId,
                    AuthAuditActor.current(actor), OffsetDateTime.now(ZoneOffset.UTC)));
        }
    }

    private static String validateDefinition(String name, Set<String> permissionCodes) {
        String normalizedName = name == null ? "" : name.strip();
        if (normalizedName.isEmpty() || normalizedName.length() > 128 || permissionCodes == null
                || permissionCodes.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new WmsException(INVALID_ROLE_INPUT);
        }
        return normalizedName;
    }

    /**
     * 校验完整目标集合，再差量维护全局关联。既有角色已持有写锁；
     * 新建角色尚未提交，其他事务不可见。保留未变关联，避免复合主键删除/插入排序冲突。
     */
    private void replacePermissions(Long roleId, Set<String> permissionCodes) {
        var desired = permissionCodes.isEmpty() ? List.<AuthPermissionEntity>of()
                : permissions.findByScopeAndApiAssignableTrueAndCodeIn(AuthRoleEntity.GLOBAL, permissionCodes);
        if (desired.size() != permissionCodes.size()) {
            throw new WmsException(PERMISSION_NOT_ASSIGNABLE);
        }
        var remaining = new HashSet<Long>();
        desired.forEach(permission -> remaining.add(permission.getId()));
        for (var link : rolePermissions.findByIdRoleIdAndScope(roleId, AuthRoleEntity.GLOBAL)) {
            if (!remaining.remove(link.getId().getPermissionId())) {
                rolePermissions.delete(link);
            }
        }
        for (Long permissionId : remaining) {
            rolePermissions.save(AuthRolePermissionEntity.global(roleId, permissionId));
        }
    }

    private AuthRoleEntity lockManagedRole(Long roleId) {
        AuthRoleEntity role = roles.findForUpdate(roleId).orElseThrow(() -> new WmsException(ROLE_NOT_FOUND));
        if (!role.isManagedGlobal()) {
            throw new WmsException(ROLE_NOT_API_MANAGED);
        }
        return role;
    }

    private static RoleDetail detail(AuthRoleEntity role, List<String> permissionCodes) {
        return new RoleDetail(role.getId().toString(), role.getCode(), role.getName(), role.isEnabled(),
                role.isApiManaged(), permissionCodes);
    }

    private static RoleView view(AuthRoleEntity role) {
        return new RoleView(role.getId().toString(), role.getCode(), role.getName(), role.isEnabled(), role.isApiManaged());
    }
}
