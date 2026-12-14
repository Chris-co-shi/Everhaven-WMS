package com.everhaven.wms.system.auth.dto;

/** 当前用户可读取的账号资料和仅本人可执行的账户写入。 */
public final class AuthPersonalAccountModels {
    private AuthPersonalAccountModels() {
    }

    /**
     * @param username 稳定登录账号
     * @param displayName 管理员维护的显示名称
     * @param employeeNumber 工号
     * @param email 本人联系邮箱
     * @param version 资料版本
     */
    public record Profile(String username, String displayName, String employeeNumber, String email, String version) {}

    /**
     * @param version 当前读取的资料版本
     * @param email 联系邮箱，空值清除
     */
    public record UpdateContact(String version, String email) {}

    /**
     * @param currentPassword 当前密码
     * @param newPassword 新密码
     */
    public record ChangePassword(String currentPassword, String newPassword) {
        @Override
        public String toString() {
            return "ChangePassword[credentials redacted]";
        }
    }
}
