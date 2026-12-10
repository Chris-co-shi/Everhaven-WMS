package com.everhaven.wms.system.menu;

import cn.hutool.core.lang.Snowflake;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.i18n.entity.I18nMessageEntity;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.menu.MenuModels.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** 维护系统导航结构，并根据当前授权、父节点状态及注册路由生成用户菜单。 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MenuService {

    // 页面基础权限由代码定义，配置项可叠加全局权限，不能降低页面准入。
    private static final Map<String, String> ROUTES = Map.of(
            "system", "", "languages", "", "messages", "",
            "menus", "system:menu:manage");
    private static final Set<String> ICONS = Set.of("grid", "folder", "languages", "messages", "menu");

    private final MenuRepository menus;
    private final AuthGlobalPermissionRepository permissions;
    private final I18nMessageRepository messages;
    private final Snowflake ids;

    public List<MenuView> all() {
        return menus.all();
    }

    public List<MenuView> current(long userId) {
        Set<String> granted = Set.copyOf(permissions.findPermissionCodes(userId));
        var children = new HashMap<String, List<MenuView>>();
        for (var item : menus.all()) {
            if (available(item, granted)) {
                children.computeIfAbsent(item.parentId(), ignored -> new ArrayList<>()).add(item);
            }
        }
        // 从可访问根节点向下展开；禁用、隐藏或未授权父节点的后代自然不可达。
        var ordered = new ArrayList<>(children.getOrDefault(null, List.of()));
        for (int index = 0; index < ordered.size(); index++) {
            var item = ordered.get(index);
            if (item.type() == MenuType.GROUP) {
                ordered.addAll(children.getOrDefault(item.id(), List.of()));
            }
        }
        // 倒序标记可访问页面及其祖先，过滤没有可访问页面的分组。
        var included = new HashSet<String>();
        for (int index = ordered.size() - 1; index >= 0; index--) {
            var item = ordered.get(index);
            if (item.type() == MenuType.PAGE || included.contains(item.id())) {
                included.add(item.id());
                included.add(item.parentId());
            }
        }
        return ordered.stream().filter(item -> included.contains(item.id())).toList();
    }

    private boolean available(MenuView item, Set<String> granted) {
        if (!item.visible() || !item.enabled()
                || (item.permissionCode() != null && !granted.contains(item.permissionCode()))) {
            return false;
        }
        if (item.type() == MenuType.GROUP) return item.routeName() == null;
        String required = item.routeName() == null ? null : ROUTES.get(item.routeName());
        return required != null && (required.isEmpty() || granted.contains(required));
    }

    @Transactional
    public MenuView create(MenuCreate request) {
        menus.lockStructure();
        var parent = validate(request, null, menus.all());
        return menus.insert(ids.nextId(), request, parent);
    }

    @Transactional
    public MenuView update(long id, MenuUpdate request) {
        menus.lockStructure();
        var items = menus.all();
        var current = items.stream().filter(item -> item.id().equals(Long.toString(id))).findFirst()
                .orElseThrow(() -> new WmsException(MenuError.NOT_FOUND));
        if (request.version() == null || request.version() < 0) throw invalid("version");
        if (current.version() != request.version()) {
            throw new OptimisticLockingFailureException("菜单版本已变化");
        }
        if (!current.code().equals(request.code())) throw invalid("code");
        var parent = validate(request, current.id(), items);
        return menus.replace(id, request, parent);
    }

    private Long validate(MenuDefinition menu, String id, List<MenuView> items) {
        if (menu.code() == null || !menu.code().matches("[A-Za-z][A-Za-z0-9_-]{0,63}")) throw invalid("code");
        if (menu.type() == null) throw invalid("type");
        if (menu.visible() == null) throw invalid("visible");
        if (menu.enabled() == null) throw invalid("enabled");
        if (menu.sortOrder() == null || menu.sortOrder() < 0) throw invalid("sortOrder");
        if (menu.icon() != null && !ICONS.contains(menu.icon())) throw invalid("icon");
        if (menu.messageKey() == null || messages.findByMessageKey(menu.messageKey())
                .filter(I18nMessageEntity::isEnabled).isEmpty()) throw invalid("messageKey");
        if (menu.permissionCode() != null && !menus.hasGlobalPermission(menu.permissionCode())) {
            throw invalid("permissionCode");
        }
        if (menu.type() == MenuType.PAGE) {
            if (menu.routeName() == null || !ROUTES.containsKey(menu.routeName())) throw invalid("routeName");
            if (id != null && items.stream().anyMatch(item -> id.equals(item.parentId()))) throw invalid("type");
        } else if (menu.routeName() != null) {
            throw invalid("routeName");
        }

        if (menu.parentId() == null) return null;
        var indexed = new HashMap<String, MenuView>();
        for (var item : items) indexed.put(item.id(), item);
        var visited = new HashSet<String>();
        for (String parent = menu.parentId(); parent != null;) {
            var node = indexed.get(parent);
            if (parent.equals(id) || !visited.add(parent) || node == null || node.type() != MenuType.GROUP) {
                throw new WmsFieldException(MenuError.INVALID_PARENT, "parentId");
            }
            parent = node.parentId();
        }
        return Long.valueOf(menu.parentId());
    }

    private WmsFieldException invalid(String field) {
        return new WmsFieldException(MenuError.INVALID, field);
    }
}
