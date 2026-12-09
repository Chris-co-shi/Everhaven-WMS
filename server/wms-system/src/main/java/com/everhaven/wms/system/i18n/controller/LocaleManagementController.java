package com.everhaven.wms.system.i18n.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.wms.system.i18n.dto.DirectorySearch;
import com.everhaven.wms.system.i18n.service.DirectoryPageService;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.CreateLocale;
import com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.UpdateLocale;
import com.everhaven.wms.system.i18n.dto.LocaleResponse;
import com.everhaven.wms.system.i18n.service.LocaleManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 提供 WMS 语言目录的 HTTP 管理接口。
 * 将列表、详情、创建、更新和软删除请求交给 {@link LocaleManagementService}。
 * 写入请求使用已认证的 WMS 用户作为审计操作人。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(LocaleManagementController.PATH)
public class LocaleManagementController {
    static final String PATH = "/i18n/locales";

    private final LocaleManagementService service;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    private final DirectoryPageService pages;

    @PostMapping("/page")
    public Result<PageResult<LocaleResponse>> page(@RequestBody PageQuery<DirectorySearch> query) {
        return Result.success(pages.locales(query));
    }

    @GetMapping
    public Result<List<LocaleResponse>> list() {
        return Result.success(service.list());
    }

    @GetMapping("/{id}")
    public Result<LocaleResponse> get(@PathVariable("id") long id) {
        return Result.success(service.get(id));
    }

    @PostMapping
    public Result<LocaleResponse> create(@RequestBody CreateLocale request) {
        return Result.success(service.create(request, Long.toString(currentUser.require().userId())));
    }

    /**
     * 提交语言目录的完整可编辑设置及客户端读取的版本。
     */
    @PutMapping("/{id}")
    public Result<LocaleResponse> update(@PathVariable("id") long id, @RequestBody UpdateLocale request) {
        return Result.success(service.update(id, request, Long.toString(currentUser.require().userId())));
    }

    /**
     * 按请求版本软删除语言目录记录。
     * 默认语言的删除条件由应用服务校验。
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") long id, @RequestParam("expectedVersion") Long expectedVersion) {
        service.delete(id, expectedVersion, Long.toString(currentUser.require().userId()));
        return Result.success();
    }
}
