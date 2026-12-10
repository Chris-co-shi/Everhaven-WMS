package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuCreate;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuUpdate;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView;
import com.everhaven.wms.system.auth.service.AuthMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 当前身份导航与受全局权限保护的菜单维护 HTTP 接口。 */
@RestController
@RequiredArgsConstructor
public class AuthMenuController {
    private static final String MANAGE = "@authGlobalAuthorization.hasPermission(authentication, 'system:menu:manage')";

    private final AuthMenuService menus;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    @GetMapping("/auth/me/menus")
    public Result<List<MenuView>> current() {
        return Result.success(menus.current(currentUser.require().userId()));
    }

    @GetMapping("/auth/admin/menus")
    @PreAuthorize(MANAGE)
    public Result<List<MenuView>> all() {
        return Result.success(menus.all());
    }

    @PostMapping("/auth/admin/menus")
    @PreAuthorize(MANAGE)
    @ResponseStatus(HttpStatus.CREATED)
    public Result<MenuView> create(@RequestBody MenuCreate request) {
        return Result.success(menus.create(request));
    }

    @PutMapping("/auth/admin/menus/{id}")
    @PreAuthorize(MANAGE)
    public Result<MenuView> update(@PathVariable("id") long id, @RequestBody MenuUpdate request) {
        return Result.success(menus.update(id, request));
    }
}
