package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.ChangePassword;
import com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile;
import com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.UpdateContact;
import com.everhaven.wms.system.auth.service.AuthAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 本人账户接口。目标账号从已认证身份取得，个人写入只允许联系资料和密码。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/me/account")
public class AuthPersonalAccountController {
    private final AuthAccountService accounts;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;

    @GetMapping
    public Result<Profile> getPersonalAccount() {
        return Result.success(accounts.personalProfile(currentUser.require().userId()));
    }

    @PatchMapping
    public Result<Profile> updatePersonalContact(@RequestBody UpdateContact request) {
        return Result.success(accounts.updatePersonalContact(currentUser.require().userId(), request.version(), request.email()));
    }

    @PostMapping("/password")
    public Result<Void> changeOwnPassword(@RequestBody ChangePassword request) {
        accounts.changeOwnPassword(currentUser.require().userId(), request.currentPassword(), request.newPassword());
        return Result.success();
    }
}
