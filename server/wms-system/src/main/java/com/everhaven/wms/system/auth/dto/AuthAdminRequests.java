package com.everhaven.wms.system.auth.dto;

/**
 * 管理员维护 WMS 账号所提交的请求类型。
 */
public final class AuthAdminRequests {

    private AuthAdminRequests() {
    }

    /**
     * 管理员创建本地账号。
     *
     * @param username 登录名
     * @param displayName 显示名称
     * @param password 初始密码
     * @param employeeNumber 选填工号
     * @param email 选填联系邮箱
     * @param note 管理员可见备注
     */
    public record CreateAccount(String username, String displayName, String password,
                                String employeeNumber, String email, String note) {
        @Override
        public String toString() {
            return "CreateAccount[credentials redacted]";
        }
    }

    /**
     * 修改账号的显示资料。
     *
     * @param displayName 新的显示名称
     */
    public record UpdateProfile(String displayName) {
    }

    /**
     * @param version 客户端读取的账号版本
     * @param displayName 显示名称
     * @param employeeNumber 选填工号
     * @param email 选填联系邮箱
     * @param note 管理员可见备注
     */
    public record SaveProfile(String version, String displayName, String employeeNumber, String email, String note) {
    }

    /**
     * 设置账号是否允许登录。
     *
     * @param enabled 目标启用状态，调用方必须显式传入
     */
    public record SetEnabled(Boolean enabled) {
    }

    /**
     * 管理员设置新的账号密码。
     *
     * @param newPassword 新密码，提交成功后原有会话会被撤销
     */
    public record ResetPassword(String newPassword) {
        @Override
        public String toString() {
            return "ResetPassword[credentials redacted]";
        }
    }
}
