package com.everhaven.wms.system.auth.error;

import com.everhaven.core.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 全局角色维护的业务拒绝码。
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthRoleErrorCode implements ErrorCode {

    ROLE_NOT_FOUND("AUTH_ROLE_NOT_FOUND", "system.auth.role.not_found", "角色不存在"),
    INVALID_ROLE_INPUT("AUTH_INVALID_ROLE_INPUT", "system.auth.role.invalid_input", "角色参数不合法"),
    ROLE_NOT_API_MANAGED("AUTH_ROLE_NOT_API_MANAGED", "system.auth.role.not_api_managed",
            "该角色由运维管理，或不属于全局作用域"),
    ROLE_DISABLED("AUTH_ROLE_DISABLED", "system.auth.role.disabled", "已停用的角色不能授予"),
    ACCOUNT_DISABLED("AUTH_ROLE_ACCOUNT_DISABLED", "system.auth.role.account_disabled", "已停用的账号不能被授予角色"),
    ACCOUNT_PASSWORD_CHANGE_REQUIRED("AUTH_ROLE_ACCOUNT_PASSWORD_CHANGE_REQUIRED",
            "system.auth.role.account_password_change_required", "账号完成首次改密后才能授予系统管理员角色"),
    PERMISSION_NOT_ASSIGNABLE("AUTH_ROLE_PERMISSION_NOT_ASSIGNABLE", "system.auth.role.permission_not_assignable",
            "所选权限不存在或不允许通过管理接口转授");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;
}
