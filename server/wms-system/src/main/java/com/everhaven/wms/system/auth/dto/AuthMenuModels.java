package com.everhaven.wms.system.auth.dto;

/**
 * 用户标准导航接口的响应。
 */
public final class AuthMenuModels {

    private AuthMenuModels() {
    }

    /**
     * 分组仅组织子项，页面关联已注册的静态路由。
     */
    public enum MenuType {GROUP, PAGE}

    /**
     * 可按父 ID 构树的扁平菜单项。
     *
     * @param id             十进制字符串主键
     * @param code           稳定菜单编码
     * @param type           分组或页面
     * @param parentId       父分组主键，顶层为空
     * @param messageKey     菜单标题消息键
     * @param routeName      静态页面路由名，分组为空
     * @param permissionCode 访问页面所需权限，可空
     * @param icon           本地图标名，可空
     * @param sortOrder      同级显示顺序
     * @param visible        是否展示
     * @param enabled        是否启用
     * @param version        标准导航数据版本
     */
    public record MenuView(String id, String code, MenuType type, String parentId, String messageKey,
                           String routeName, String permissionCode, String icon, int sortOrder,
                           boolean visible, boolean enabled, int version) {
    }
}
