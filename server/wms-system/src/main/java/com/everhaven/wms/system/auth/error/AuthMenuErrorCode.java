package com.everhaven.wms.system.auth.error;

import com.everhaven.core.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/** 菜单维护失败时提供给客户端的业务错误。 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthMenuErrorCode implements ErrorCode {
    INVALID("MENU_INVALID", "system.menu.invalid", "菜单字段不合法"),
    INVALID_PARENT("MENU_INVALID_PARENT", "system.menu.invalid_parent", "请选用不属于当前子树的现有父分组"),
    NOT_FOUND("MENU_NOT_FOUND", "system.menu.not_found", "菜单不存在");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;
}
