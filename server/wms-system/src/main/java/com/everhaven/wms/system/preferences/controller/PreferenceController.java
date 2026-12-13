package com.everhaven.wms.system.preferences.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.*;
import com.everhaven.wms.system.preferences.service.PreferenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 提供偏好维护接口，个人配置始终使用当前认证身份。 */
@RestController
@RequestMapping("/system/preferences")
@RequiredArgsConstructor
public class PreferenceController {
    private final PreferenceService preferences;
    private final CurrentUserProvider<WmsAuthenticatedUser> current;

    @GetMapping("/startup")
    public Result<Startup> startup() { return Result.success(preferences.startup()); }

    @GetMapping("/defaults")
    public Result<View> defaults() { return Result.success(preferences.defaults()); }

    @PatchMapping("/defaults")
    public Result<View> defaults(@RequestBody Change change) {
        return Result.success(preferences.updateDefaults(change, Long.toString(current.require().userId())));
    }

    @GetMapping("/me")
    public Result<View> me() { return Result.success(preferences.personal(current.require().userId())); }

    @PatchMapping("/me")
    public Result<View> me(@RequestBody Change change) {
        return Result.success(preferences.updatePersonal(current.require().userId(), change));
    }

    @PostMapping("/me/reset")
    public Result<View> reset(@RequestBody Reset reset) {
        return Result.success(preferences.reset(current.require().userId(), reset));
    }

    @GetMapping("/options")
    public Result<Options> options() { return Result.success(preferences.options()); }
}
