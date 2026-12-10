package com.everhaven.wms.system.menu;

import com.everhaven.wms.system.menu.MenuModels.MenuDefinition;
import com.everhaven.wms.system.menu.MenuModels.MenuView;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/** 读写导航配置，结构变动在 PostgreSQL 事务锁内检查和提交。 */
@Repository
@RequiredArgsConstructor
class MenuRepository {

    private static final DataClassRowMapper<MenuView> ROW = DataClassRowMapper.newInstance(MenuView.class);
    private static final String FIELDS = """
            id, code, type, parent_id, message_key, route_name, permission_code, icon, sort_order,
            visible, enabled, version
            """;
    private final NamedParameterJdbcTemplate jdbc;

    List<MenuView> all() {
        return jdbc.getJdbcOperations().query("select " + FIELDS + " from system_menu order by sort_order, id", ROW);
    }

    void lockStructure() {
        // 维护属于低频配置操作；此锁串行结构变更且不阻塞普通导航读取。
        jdbc.getJdbcOperations().execute("lock table system_menu in share row exclusive mode");
    }

    boolean hasGlobalPermission(String code) {
        return Boolean.TRUE.equals(jdbc.getJdbcOperations().queryForObject(
                "select exists(select from auth_permission where scope = 'GLOBAL' and code = ?)", Boolean.class, code));
    }

    private MapSqlParameterSource parameters(long id, MenuDefinition menu, Long parentId) {
        return new MapSqlParameterSource()
                .addValue("id", id).addValue("code", menu.code()).addValue("type", menu.type().name())
                .addValue("parent", parentId).addValue("key", menu.messageKey()).addValue("route", menu.routeName())
                .addValue("permission", menu.permissionCode()).addValue("icon", menu.icon())
                .addValue("sort", menu.sortOrder()).addValue("visible", menu.visible()).addValue("enabled", menu.enabled());
    }

    MenuView insert(long id, MenuDefinition menu, Long parentId) {
        return jdbc.queryForObject("""
                insert into system_menu (id, code, type, parent_id, message_key, route_name, permission_code, icon,
                                         sort_order, visible, enabled)
                values (:id, :code, :type, :parent, :key, :route, :permission, :icon, :sort, :visible, :enabled)
                returning
                """ + FIELDS, parameters(id, menu, parentId), ROW);
    }

    MenuView replace(long id, MenuDefinition menu, Long parentId) {
        return jdbc.queryForObject("""
                update system_menu set type = :type, parent_id = :parent, message_key = :key, route_name = :route,
                    permission_code = :permission, icon = :icon, sort_order = :sort, visible = :visible,
                    enabled = :enabled, version = version + 1
                where id = :id returning
                """ + FIELDS, parameters(id, menu, parentId), ROW);
    }
}
