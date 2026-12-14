package com.everhaven.wms.system.auth.dto;

import java.util.List;
import java.util.Set;

/**
 * 全局角色管理接口使用的请求和响应。
 */
public final class AuthRoleModels {

    private AuthRoleModels() {
    }

    /**
     * 管理员提交的全局角色定义。
     *
     * @param code 角色编码
     * @param name 角色显示名称
     * @param permissionCodes 从可转授权限目录选择的权限编码
     */
    public record CreateRole(String code, String name, Set<String> permissionCodes) {
    }

    /**
     * 替换全局角色的名称与权限集合。
     * @param name 角色显示名称
     * @param permissionCodes 完整的权限编码集合，空集合表示清除权限
     * @param version 编辑页面读取的角色版本，旧调用可省略
     */
    public record UpdateRole(String name, Set<String> permissionCodes, String version) {
    }

    /**
     * 切换角色是否参与鉴权，已有授予关系继续保留。
     * @param enabled 目标启用状态
     * @param version 编辑页面读取的角色版本，旧调用可省略
     */
    public record SetRoleEnabled(Boolean enabled, String version) {
    }

    /**
     * 全局角色的显示数据。
     *
     * @param id 字符串形式的角色 ID
     * @param code 角色编码
     * @param name 角色显示名称
     * @param enabled 角色是否启用
     * @param apiManaged 是否允许通过管理接口维护角色及其授予
     * @param version 角色版本，以字符串传输
     */
    public record RoleView(String id, String code, String name, boolean enabled, boolean apiManaged, String version) {
    }

    /**
     * 角色详情，包含当前持久化的权限编码。
     * @param id 字符串形式的角色 ID
     * @param code 角色编码
     * @param name 角色显示名称
     * @param enabled 角色是否启用
     * @param apiManaged 是否允许通过管理接口维护角色及其授予
     * @param version 角色版本，以字符串传输
     * @param permissionCodes 当前配置的权限编码，按编码排序
     */
    public record RoleDetail(String id, String code, String name, boolean enabled, boolean apiManaged,
                             List<String> permissionCodes, String version) {
    }

    /**
     * 全局权限目录中的一项。
     *
     * @param code 权限编码
     * @param name 权限显示名称
     * @param apiAssignable 是否允许添加到可管理角色
     */
    public record PermissionView(String code, String name, boolean apiAssignable) {
    }
}
