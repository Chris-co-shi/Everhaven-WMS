package com.everhaven.wms.system.enterprise;

import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.enterprise.EnterpriseProfileService.Change;
import com.everhaven.wms.system.enterprise.EnterpriseProfileService.View;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 提供已授权人员读取与维护单实例企业档案的入口。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/system/enterprise")
public class EnterpriseProfileController {
    private final EnterpriseProfileService profiles;
    private final CurrentUserProvider<WmsAuthenticatedUser> current;

    @GetMapping
    @PreAuthorize("@authGlobalAuthorization.hasPermission(authentication, 'system:enterprise:read')")
    public Result<View> getEnterpriseProfile() {
        return Result.success(profiles.get());
    }

    @PutMapping
    @PreAuthorize("@authGlobalAuthorization.hasPermission(authentication, 'system:enterprise:write')")
    public Result<View> updateEnterpriseProfile(@RequestBody Change change) {
        return Result.success(profiles.update(change, Long.toString(current.require().userId())));
    }
}
