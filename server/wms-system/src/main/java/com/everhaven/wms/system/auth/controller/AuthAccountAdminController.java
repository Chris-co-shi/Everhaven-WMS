package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthAccountPageParams;
import com.everhaven.wms.system.auth.dto.AuthAccountView;
import com.everhaven.wms.system.auth.dto.AuthAdminRequests.CreateAccount;
import com.everhaven.wms.system.auth.dto.AuthAdminRequests.ResetPassword;
import com.everhaven.wms.system.auth.dto.AuthAdminRequests.SetEnabled;
import com.everhaven.wms.system.auth.dto.AuthAdminRequests.SaveProfile;
import com.everhaven.wms.system.auth.dto.AuthAdminRequests.UpdateProfile;
import com.everhaven.wms.system.auth.service.AuthAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 提供管理员查询和维护账号的 HTTP 接口，审计操作者取自当前认证身份。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/admin/users")
public class AuthAccountAdminController {

    private static final String CAN_READ = "@authGlobalAuthorization.hasPermission(authentication, 'auth:user:read')";
    private static final String CAN_MANAGE = "@authGlobalAuthorization.hasPermission(authentication, 'auth:user:manage')";
    private static final String CAN_SET_ENABLED =
            "@authGlobalAuthorization.hasPermission(authentication, 'auth:user:set-enabled')";
    private static final String CAN_RESET_PASSWORD =
            "@authGlobalAuthorization.hasPermission(authentication, 'auth:user:reset-password')";

    private final AuthAccountService accounts;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    @PostMapping("/page")
    @PreAuthorize(CAN_READ)
    public Result<PageResult<AuthAccountView>> page(@RequestBody PageQuery<AuthAccountPageParams> query) {
        return Result.success(accounts.page(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public Result<AuthAccountView> get(@PathVariable("id") Long id) {
        return Result.success(accounts.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_MANAGE)
    public Result<AuthAccountView> create(@RequestBody CreateAccount request) {
        return Result.success(accounts.createTemporary(request.username(), request.displayName(), request.password(),
                Long.toString(currentUser.require().userId()), request.employeeNumber(), request.email(), request.note()));
    }

    @PatchMapping("/{id}")
    @PreAuthorize(CAN_MANAGE)
    public Result<AuthAccountView> update(
            @PathVariable("id") Long id, @RequestBody UpdateProfile request) {
        return Result.success(accounts.updateDisplayName(
                id, request.displayName(), Long.toString(currentUser.require().userId())));
    }

    @PutMapping("/{id}/profile")
    @PreAuthorize(CAN_MANAGE)
    public Result<AuthAccountView> saveProfile(@PathVariable("id") Long id, @RequestBody SaveProfile request) {
        return Result.success(accounts.saveProfile(id, request.version(), request.displayName(),
                request.employeeNumber(), request.email(), request.note(), Long.toString(currentUser.require().userId())));
    }

    @PutMapping("/{id}/enabled")
    @PreAuthorize(CAN_SET_ENABLED)
    public Result<AuthAccountView> setEnabled(
            @PathVariable("id") Long id, @RequestBody SetEnabled request) {
        return Result.success(accounts.setEnabled(id, request.enabled(), Long.toString(currentUser.require().userId())));
    }

    @PostMapping("/{id}/password-reset")
    @PreAuthorize(CAN_RESET_PASSWORD)
    public Result<Void> resetPassword(
            @PathVariable("id") Long id, @RequestBody ResetPassword request) {
        accounts.resetPassword(id, request.newPassword(), true, Long.toString(currentUser.require().userId()));
        return Result.success();
    }
}
