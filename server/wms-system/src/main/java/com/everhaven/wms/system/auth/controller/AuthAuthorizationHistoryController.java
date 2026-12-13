package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry;
import com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter;
import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 为拥有审计权限的管理员提供授权历史查询。
 */
@RestController
@RequiredArgsConstructor
public class AuthAuthorizationHistoryController {

    private final AuthSecurityAuditService audit;

    @PostMapping("/auth/admin/authorization-history/page")
    @PreAuthorize("@authGlobalAuthorization.hasPermission(authentication, 'auth:audit:read')")
    public Result<PageResult<Entry>> page(@RequestBody PageQuery<Filter> query) {
        return Result.success(audit.page(query));
    }

    @PostMapping("/auth/admin/management-history/page")
    @PreAuthorize("@authGlobalAuthorization.hasPermission(authentication, 'auth:audit:read')")
    public Result<PageResult<Entry>> managementPage(@RequestBody PageQuery<Filter> query,
            @RequestParam(name = "eventType", required = false) String eventType) {
        return Result.success(audit.managementPage(query, eventType));
    }
}
