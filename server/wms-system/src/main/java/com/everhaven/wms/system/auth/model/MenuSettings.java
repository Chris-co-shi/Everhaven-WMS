package com.everhaven.wms.system.auth.model;

/**
 * 已校验的菜单配置，不包含 HTTP 请求版本或字符串父节点标识。
 *
 * @param type 菜单类别
 * @param parentId 已解析的父节点 ID，顶层为空
 * @param messageKey 已校验的标题消息键
 * @param routeName 页面路由，分组为空
 * @param permissionCode 附加权限，可空
 * @param icon 图标，可空
 * @param sortOrder 同级顺序
 * @param visible 是否展示
 * @param enabled 是否启用
 */
public record MenuSettings(Type type, Long parentId, String messageKey, String routeName,
                           String permissionCode, String icon, int sortOrder, boolean visible, boolean enabled) {
    /** 持久化菜单类型，枚举值与现有数据库定义一致。 */
    public enum Type { GROUP, PAGE }
}
