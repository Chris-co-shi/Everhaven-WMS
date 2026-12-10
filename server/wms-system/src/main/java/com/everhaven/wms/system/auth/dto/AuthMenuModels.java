package com.everhaven.wms.system.auth.dto;

/**
 * 菜单维护与用户导航接口的请求和响应。
 */
public final class AuthMenuModels {

    private AuthMenuModels() {
    }

    /**
     * 分组仅组织子项，页面关联已注册的静态路由。
     */
    public enum MenuType {GROUP, PAGE}

    /**
     * 创建及替换菜单时共同校验的定义字段。
     */
    public interface MenuDefinition {
        String code();

        MenuType type();

        String parentId();

        String messageKey();

        String routeName();

        String permissionCode();

        String icon();

        Integer sortOrder();

        Boolean visible();

        Boolean enabled();
    }

    /**
     * 创建菜单节点。
     *
     * @param code           唯一且固定的菜单编码
     * @param type           分组或页面
     * @param parentId       父分组 ID，顶层为空
     * @param messageKey     已启用的国际化消息键
     * @param routeName      已注册的页面路由名，分组为空
     * @param permissionCode 额外要求的全局权限，可空
     * @param icon           本地图标名，可空
     * @param sortOrder      同级显示顺序
     * @param visible        是否展示
     * @param enabled        是否启用
     */
    public record MenuCreate(String code, MenuType type, String parentId, String messageKey,
                             String routeName, String permissionCode, String icon, Integer sortOrder,
                             Boolean visible, Boolean enabled) implements MenuDefinition {
    }

    /**
     * 替换一个菜单节点，允许改挂其他父分组。
     *
     * @param code           原菜单编码
     * @param type           分组或页面
     * @param parentId       目标父分组 ID，顶层为空
     * @param messageKey     已启用的国际化消息键
     * @param routeName      已注册的页面路由名，分组为空
     * @param permissionCode 额外要求的全局权限，可空
     * @param icon           本地图标名，可空
     * @param sortOrder      同级显示顺序
     * @param visible        是否展示
     * @param enabled        是否启用
     * @param version        上次读取的版本
     */
    public record MenuUpdate(String code, MenuType type, String parentId, String messageKey,
                             String routeName, String permissionCode, String icon, Integer sortOrder,
                             Boolean visible, Boolean enabled, Integer version) implements MenuDefinition {
    }

    /**
     * 可按父 ID 构树的扁平菜单项。
     *
     * @param id             十进制字符串主键
     * @param code           稳定菜单编码
     * @param type           分组或页面
     * @param parentId       父分组主键，顶层为空
     * @param messageKey     菜单标题消息键
     * @param routeName      静态页面路由名，分组为空
     * @param permissionCode 节点配置的权限，可空
     * @param icon           本地图标名，可空
     * @param sortOrder      同级显示顺序
     * @param visible        是否展示
     * @param enabled        是否启用
     * @param version        保存时必须匹配的版本
     */
    public record MenuView(String id, String code, MenuType type, String parentId, String messageKey,
                           String routeName, String permissionCode, String icon, int sortOrder,
                           boolean visible, boolean enabled, int version) {
    }
}
