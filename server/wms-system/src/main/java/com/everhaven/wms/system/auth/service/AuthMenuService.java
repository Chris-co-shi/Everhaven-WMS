package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuType;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 根据已发布的产品树及实时全局授权返回标准导航。历史自定义菜单只供运维追溯。 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthMenuService {
    private final AuthGlobalPermissionRepository permissions;
    @Value("${wms.masterdata.units-enabled:false}")
    private boolean unitsEnabled;

    public List<MenuView> current(long userId) {
        Set<String> granted = Set.copyOf(permissions.findPermissionCodes(userId));
        var entries = new ArrayList<MenuView>();
        if (unitsEnabled) {
            addGroup(entries, granted, group("-502", "masterdata", null, "navigation.masterdata", 10),
                    List.of(page("-503", "uom-categories", "-502", "navigation.uom-categories", "grid", 10,
                            "page:masterdata:units")));
        }
        var administration = group("-102", "administration", null, "navigation.system-management", 20);
        var systemEntries = new ArrayList<MenuView>();
        addGroup(systemEntries, granted, group("-601", "access", "-102", "navigation.access", 10), List.of(
                page("-611", "users", "-601", "navigation.users", "grid", 10, "auth:user:read"),
                page("-612", "roles", "-601", "navigation.roles", "grid", 20, "auth:role:read")));
        addGroup(systemEntries, granted, group("-602", "security", "-102", "navigation.security", 20), List.of(
                page("-613", "sessions", "-602", "navigation.sessions", "grid", 10, "auth:session:read"),
                page("-614", "audit", "-602", "navigation.audit", "grid", 20, "auth:audit:read")));
        addGroup(systemEntries, granted, group("-603", "appsettings", "-102", "navigation.appsettings", 30), List.of(
                page("-615", "enterprise", "-603", "navigation.enterprise", "grid", 10, "system:enterprise:read"),
                page("-405", "preferences-defaults", "-603", "navigation.preferences-defaults", "grid", 20,
                        "system:preferences:manage"),
                page("-103", "languages", "-603", "navigation.languages", "languages", 30, "i18n:locale:write"),
                page("-104", "messages", "-603", "navigation.messages", "messages", 40, "i18n:translation:write")));
        if (!systemEntries.isEmpty()) {
            entries.add(administration);
            entries.addAll(systemEntries);
        }
        return List.copyOf(entries);
    }

    private static void addGroup(List<MenuView> target, Set<String> granted, MenuView group, List<MenuView> candidates) {
        var accessible = candidates.stream()
                .filter(page -> page.permissionCode() == null || granted.contains(page.permissionCode()))
                .toList();
        if (!accessible.isEmpty()) {
            target.add(group);
            target.addAll(accessible);
        }
    }

    private static MenuView group(String id, String code, String parent, String key, int order) {
        return new MenuView(id, code, MenuType.GROUP, parent, key, null, null, "folder", order, true, true, 1);
    }

    private static MenuView page(String id, String route, String parent, String key, String icon, int order, String permission) {
        return new MenuView(id, route, MenuType.PAGE, parent, key, route, permission, icon, order, true, true, 1);
    }
}
