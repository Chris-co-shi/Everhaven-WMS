package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry;
import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Filter;
import com.everhaven.wms.system.auth.service.AuthLoginAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供具备审计权限的管理员查询已提交的登录和退出历史。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/admin/login-history")
public class AuthLoginHistoryAdminController {

    private final AuthLoginAuditService audit;

    @PostMapping("/page")
    @PreAuthorize("@authGlobalAuthorization.hasPermission(authentication, 'auth:audit:read')")
    public Result<PageResult<Entry>> page(@RequestBody PageQuery<Filter> query) {
        return Result.success(audit.page(query));
    }
}
