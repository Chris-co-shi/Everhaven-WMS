package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Filter;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revoke;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.RevokeAll;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session;
import com.everhaven.wms.system.auth.service.AuthManagementSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** 提供按目标账号查询、终止会话及核对全撤原命令的 HTTP 入口。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/admin/users/{userId}/sessions")
public class AuthManagementSessionController {
    private final AuthManagementSessionService sessions;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    @PostMapping("/page")
    public Result<PageResult<Session>> page(@PathVariable("userId") long userId, @RequestBody PageQuery<Filter> query) {
        return Result.success(sessions.page(userId, currentUser.require().userId(), query));
    }

    @PostMapping("/{sessionId}/revoke")
    public Result<Revocation> revoke(@PathVariable("userId") long userId, @PathVariable("sessionId") long sessionId,
                                     @RequestBody Revoke command) {
        return Result.success(sessions.revoke(userId, sessionId, currentUser.require().userId(), command.reason()));
    }

    @PostMapping("/revoke-all")
    public Result<Revocation> revokeAll(@PathVariable("userId") long userId, @RequestBody RevokeAll command) {
        return Result.success(sessions.revokeAll(userId, currentUser.require().userId(),
                command.commandId(), command.reason()));
    }

    @GetMapping("/revocations/{commandId}")
    public Result<Revocation> findRevocation(@PathVariable("userId") long userId,
                                            @PathVariable("commandId") UUID commandId) {
        return Result.success(sessions.findRevocation(userId, currentUser.require().userId(), commandId));
    }
}
