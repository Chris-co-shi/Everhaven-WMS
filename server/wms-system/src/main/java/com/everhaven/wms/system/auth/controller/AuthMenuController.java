package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView;
import com.everhaven.wms.system.auth.service.AuthMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 返回当前身份可访问的产品标准导航。 */
@RestController
@RequiredArgsConstructor
public class AuthMenuController {
    private final AuthMenuService menus;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    @GetMapping("/auth/me/menus")
    public Result<List<MenuView>> current() {
        return Result.success(menus.current(currentUser.require().userId()));
    }
}
