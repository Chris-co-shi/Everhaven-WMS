// 此文件由 pnpm api:generate 生成。
export interface paths {
    "/auth/admin/authorization-history/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_authorization_history_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/login-history/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_login_history_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/management-history/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_management_history_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/permissions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_permissions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/roles": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_roles"];
        put?: never;
        post: operations["post_auth_admin_roles"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/roles/{roleId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_roles_roleId"];
        put: operations["put_auth_admin_roles_roleId"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/roles/{roleId}/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["put_auth_admin_roles_roleId_enabled"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_users"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_users_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_users_id"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch: operations["patch_auth_admin_users_id"];
        trace?: never;
    };
    "/auth/admin/users/{id}/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["put_auth_admin_users_id_enabled"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{id}/password-reset": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_users_id_password_reset"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{id}/profile": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["put_auth_admin_users_id_profile"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/effective-permissions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_users_userId_effective_permissions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/roles": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_users_userId_roles"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/roles/{roleId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["put_auth_admin_users_userId_roles_roleId"];
        post?: never;
        delete: operations["delete_auth_admin_users_userId_roles_roleId"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/sessions/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_users_userId_sessions_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/sessions/revocations/{commandId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_admin_users_userId_sessions_revocations_commandId"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/sessions/revoke-all": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_users_userId_sessions_revoke_all"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/admin/users/{userId}/sessions/{sessionId}/revoke": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_admin_users_userId_sessions_sessionId_revoke"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/login": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_login"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/logout": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_logout"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_me"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/me/account": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_me_account"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch: operations["patch_auth_me_account"];
        trace?: never;
    };
    "/auth/me/account/password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_me_account_password"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/me/menus": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_auth_me_menus"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/password/complete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_password_complete"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/auth/refresh": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_auth_refresh"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/locales": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_locales"];
        put?: never;
        post: operations["post_i18n_locales"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/locales/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_i18n_locales_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/locales/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_locales_id"];
        put: operations["put_i18n_locales_id"];
        post?: never;
        delete: operations["delete_i18n_locales_id"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/messages": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_messages"];
        put?: never;
        post: operations["post_i18n_messages"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/messages/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_i18n_messages_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/messages/{messageKey}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_messages_messageKey"];
        put: operations["put_i18n_messages_messageKey"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/messages/{messageKey}/translations/{localeCode}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["put_i18n_messages_messageKey_translations_localeCode"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/messages/{messageKey}/translations/{localeCode}/duplicates": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_i18n_messages_messageKey_translations_localeCode_duplicates"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/messages/{messageKey}/translations/{localeCode}/restore-standard": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_i18n_messages_messageKey_translations_localeCode_restore_standard"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/runtime/bootstrap": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_runtime_bootstrap"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/runtime/bundle": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_runtime_bundle"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/i18n/runtime/locales": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_i18n_runtime_locales"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/commands/{requestId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_masterdata_units_commands_requestId"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_masterdata_units_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/preview-conversion": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_masterdata_units_preview_conversion"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/preview-quantity": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_masterdata_units_preview_quantity"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/save": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_masterdata_units_save"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_masterdata_units_id"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/{id}/actions/{action}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_masterdata_units_id_actions_action"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/{id}/dependencies": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_masterdata_units_id_dependencies"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/masterdata/units/{id}/history/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_masterdata_units_id_history_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/system/enterprise": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_system_enterprise"];
        put: operations["put_system_enterprise"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/system/preferences/defaults": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_system_preferences_defaults"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch: operations["patch_system_preferences_defaults"];
        trace?: never;
    };
    "/system/preferences/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_system_preferences_me"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch: operations["patch_system_preferences_me"];
        trace?: never;
    };
    "/system/preferences/me/reset": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_system_preferences_me_reset"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/system/preferences/options": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_system_preferences_options"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/system/preferences/startup": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_system_preferences_startup"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/commands/{requestId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_uom_category_commands_requestId"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_uom_category_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/save": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_uom_category_save"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_uom_category_id"];
        put?: never;
        post?: never;
        delete: operations["delete_uom_category_id"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/{id}/actions/{action}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_uom_category_id_actions_action"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/{id}/dependencies": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_uom_category_id_dependencies"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/uom-category/{id}/history/page": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["post_uom_category_id_history_page"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        WmsFailure: {
            code: string;
            data: components["schemas"]["com.everhaven.wms.config.WmsExceptionHandler.FieldErrors"] | null;
            message: string;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomCategoryPageParams": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.masterdata.dto.UomCategoryPageParams"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomModels.Search": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.Search"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthAccountPageParams": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAccountPageParams"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Filter": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Filter"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Filter": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Filter"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter"] | null;
        };
        "com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.i18n.dto.DirectorySearch": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            params?: components["schemas"]["com.everhaven.wms.system.i18n.dto.DirectorySearch"] | null;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.masterdata.dto.UomCategoryResponse"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomModels.View": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.View"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthAccountView": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAccountView"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.LocaleResponse": {
            /** Format: int64 */
            pageNo: number;
            /** Format: int64 */
            pageSize: number;
            records: components["schemas"]["com.everhaven.wms.system.i18n.dto.LocaleResponse"][];
            /** Format: int64 */
            total: number;
            /** Format: int64 */
            totalPages: number;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomModels.View": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomModels.View"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthAccountView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthAccountView"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.LocaleResponse": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.LocaleResponse"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.i18n.model.I18nBundle": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.i18n.model.I18nBundle"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomCategoryResponse"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.Conversion": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.Conversion"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.QuantityCheck": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.QuantityCheck"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.View": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.View"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.CommandResult": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.CommandResult"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.Dependencies": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.Dependencies"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.Receipt": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.Receipt"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthAccountView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAccountView"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthCurrentUserView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthCurrentUserView"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthLoginResponse": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthLoginResponse"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.enterprise.EnterpriseProfileService.View": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.enterprise.EnterpriseProfileService.View"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.LocaleResponse": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.i18n.dto.LocaleResponse"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.Options": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Options"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.Startup": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Startup"];
            message: string;
        };
        "com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.View": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.View"];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.lang.Void": {
            /** @enum {string} */
            code: "success";
            data: null;
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView"][];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthRoleModels.PermissionView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.PermissionView"][];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView"][];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary"][];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.i18n.dto.LocaleResponse": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.i18n.dto.LocaleResponse"][];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.i18n.service.I18nRuntimeResources.Language": {
            /** @enum {string} */
            code: "success";
            data: components["schemas"]["com.everhaven.wms.system.i18n.service.I18nRuntimeResources.Language"][];
            message: string;
        };
        "com.everhaven.core.entity.ResultJava.util.ListJava.lang.String": {
            /** @enum {string} */
            code: "success";
            data: string[];
            message: string;
        };
        "com.everhaven.i18n.model.I18nBundle": {
            effectiveLocale: string;
            messages: {
                [key: string]: string;
            };
            requestedLocale: string | null;
        };
        "com.everhaven.wms.config.WmsExceptionHandler.FieldErrors": {
            violations: components["schemas"]["com.everhaven.wms.config.WmsExceptionHandler.FieldViolation"][];
        };
        "com.everhaven.wms.config.WmsExceptionHandler.FieldViolation": {
            code: string;
            field: string;
            message: string;
        };
        "com.everhaven.wms.masterdata.dto.UomCategoryPageParams": {
            descending?: boolean | null;
            keyword?: string | null;
            sortBy?: ("CODE" | "NAME" | "REVISION") | null;
            status?: ("ENABLED" | "DISABLED" | "VOID") | null;
        };
        "com.everhaven.wms.masterdata.dto.UomCategoryResponse": {
            code: string;
            id: string;
            name: string;
            /** Format: int32 */
            revision: number;
            /** @enum {string} */
            status: "ENABLED" | "DISABLED" | "VOID";
        };
        "com.everhaven.wms.masterdata.dto.UomCategorySaveRequest": {
            code: string;
            id?: string | null;
            name: string;
            revision?: number | null;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.CheckQuantity": {
            quantity: string;
            sourceUnitId: string;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.Conversion": {
            /** Format: int32 */
            categoryRevision: number;
            ratioDen: string;
            ratioNum: string;
            /** Format: int32 */
            referenceRevision: number;
            referenceUnitId: string;
            sourceQuantity: string;
            /** Format: int32 */
            sourceRevision: number;
            targetQuantity: string;
            /** Format: int32 */
            targetRevision: number;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.Convert": {
            quantity: string;
            sourceUnitId: string;
            targetUnitId: string;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.QuantityCheck": {
            /** Format: int32 */
            defaultScale: number;
            quantity: string;
            /** Format: int32 */
            revision: number;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.Save": {
            categoryId: string;
            code: string;
            /** Format: int32 */
            defaultScale: number;
            id?: string | null;
            name: string;
            refDen?: string | null;
            refNum?: string | null;
            referenceUnit: boolean;
            revision?: number | null;
            symbol?: string | null;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.Search": {
            categoryId?: string | null;
            keyword?: string | null;
            status?: ("ENABLED" | "DISABLED" | "VOID") | null;
        };
        "com.everhaven.wms.masterdata.dto.UomModels.View": {
            categoryId: string;
            categoryName: string;
            /** @enum {string} */
            categoryStatus: "ENABLED" | "DISABLED" | "VOID";
            code: string;
            /** Format: int32 */
            defaultScale: number;
            eligibleForNewUse: boolean;
            id: string;
            name: string;
            refDen: string | null;
            refNum: string | null;
            referenceUnit: boolean;
            /** Format: int32 */
            revision: number;
            /** @enum {string} */
            status: "ENABLED" | "DISABLED" | "VOID";
            symbol: string | null;
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.CatalogSnapshot": {
            categoryId: string | null;
            code: string;
            defaultScale: number | null;
            id: string;
            name: string;
            refDen: string | null;
            refNum: string | null;
            referenceUnit: boolean | null;
            /** Format: int32 */
            revision: number;
            /** @enum {string} */
            status: "ENABLED" | "DISABLED" | "VOID";
            symbol: string | null;
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.Command": {
            reason: string;
            /** Format: uuid */
            requestId: string;
            /** Format: int32 */
            revision: number;
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.CommandResult": {
            eventId: string;
            objectId: string;
            /** @enum {string} */
            operation: "SAVE" | "ENABLE" | "DISABLE" | "VOID" | "DELETE";
            /** Format: uuid */
            requestId: string;
            result: string;
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.Dependencies": {
            allowed: boolean;
            blockers: string[];
            /** Format: int32 */
            revision: number;
            warnings: string[];
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry": {
            /** @enum {string} */
            action: "SAVE" | "ENABLE" | "DISABLE" | "VOID" | "DELETE";
            actorId: string;
            after: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.CatalogSnapshot"] | null;
            before: components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.CatalogSnapshot"] | null;
            /** Format: uuid */
            correlationId: string;
            eventId: string;
            objectId: string;
            /** @enum {string} */
            objectType: "CATEGORY" | "UNIT";
            /** Format: date-time */
            occurredAt: string;
            reason: string | null;
            /** Format: uuid */
            requestId: string;
            result: string;
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter": {
            action?: ("SAVE" | "ENABLE" | "DISABLE" | "VOID" | "DELETE") | null;
            from?: string | null;
            to?: string | null;
        };
        "com.everhaven.wms.masterdata.dto.UomOperations.Receipt": {
            deleted: boolean;
            eventId: string;
            objectId: string;
            status: ("ENABLED" | "DISABLED" | "VOID") | null;
        };
        "com.everhaven.wms.system.auth.controller.AuthController.CompletePassword": {
            newPassword: string;
            temporaryPassword: string;
            username: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthAccountPageParams": {
            enabled?: boolean | null;
            keyword?: string | null;
            mustChangePassword?: boolean | null;
            username?: string | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthAccountView": {
            /** Format: date-time */
            createdAt: string;
            createdBy: string;
            displayName: string;
            email: string | null;
            employeeNumber: string | null;
            enabled: boolean;
            id: string;
            lastSuccessfulLogin: string | null;
            mustChangePassword: boolean;
            note: string | null;
            roleNames: string[];
            /** Format: date-time */
            updatedAt: string;
            updatedBy: string;
            username: string;
            version: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthAdminRequests.CreateAccount": {
            displayName: string;
            email?: string | null;
            employeeNumber?: string | null;
            note?: string | null;
            password: string;
            username: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthAdminRequests.ResetPassword": {
            newPassword: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthAdminRequests.SaveProfile": {
            displayName: string;
            email?: string | null;
            employeeNumber?: string | null;
            note?: string | null;
            version: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthAdminRequests.SetEnabled": {
            enabled: boolean;
        };
        "com.everhaven.wms.system.auth.dto.AuthAdminRequests.UpdateProfile": {
            displayName: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthCurrentUserView": {
            displayName: string;
            enabled: boolean;
            id: string;
            permissions: string[];
            roles: string[];
            username: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry": {
            eventType: string;
            id: string;
            /** Format: date-time */
            occurredAt: string;
            outcome: string;
            requestId: string | null;
            sessionId: string | null;
            sourceIp: string | null;
            userAgent: string | null;
            userId: string | null;
            username: string | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Filter": {
            from?: string | null;
            outcome?: string | null;
            to?: string | null;
            userId?: string | null;
            username?: string | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthLoginRequest": {
            password: string;
            username: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthLoginResponse": {
            accessToken: string;
            /** Format: int64 */
            expiresIn: number;
            /** @enum {string} */
            tokenType: "Bearer";
        };
        "com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Filter": {
            status?: ("ACTIVE" | "ENDED" | "EXPIRED") | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation": {
            /** Format: date-time */
            recordedAt: string;
            /** Format: int32 */
            revokedCount: number;
        };
        "com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revoke": {
            reason: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.RevokeAll": {
            /** Format: uuid */
            commandId: string;
            reason: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session": {
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            expiresAt: string;
            id: string;
            loginIp: string | null;
            loginUserAgent: string | null;
            revokedAt: string | null;
            /** @enum {string} */
            status: "ACTIVE" | "ENDED" | "EXPIRED";
        };
        "com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView": {
            code: string;
            enabled: boolean;
            icon: string | null;
            id: string;
            messageKey: string;
            parentId: string | null;
            permissionCode: string | null;
            routeName: string | null;
            /** Format: int32 */
            sortOrder: number;
            /** @enum {string} */
            type: "GROUP" | "PAGE";
            /** Format: int32 */
            version: number;
            visible: boolean;
        };
        "com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.ChangePassword": {
            currentPassword: string;
            newPassword: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile": {
            displayName: string;
            email: string | null;
            employeeNumber: string | null;
            username: string;
            version: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.UpdateContact": {
            email?: string | null;
            version: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthRoleModels.CreateRole": {
            code: string;
            name: string;
            permissionCodes: string[];
        };
        "com.everhaven.wms.system.auth.dto.AuthRoleModels.PermissionView": {
            apiAssignable: boolean;
            code: string;
            name: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail": {
            apiManaged: boolean;
            code: string;
            enabled: boolean;
            id: string;
            name: string;
            permissionCodes: string[];
            version: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView": {
            apiManaged: boolean;
            code: string;
            enabled: boolean;
            id: string;
            name: string;
            version: string;
        };
        "com.everhaven.wms.system.auth.dto.AuthRoleModels.SetRoleEnabled": {
            enabled: boolean;
            version?: string | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthRoleModels.UpdateRole": {
            name: string;
            permissionCodes: string[];
            version?: string | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry": {
            actorSubject: string | null;
            actorUsername: string | null;
            details: {
                [key: string]: unknown;
            };
            eventType: string;
            id: string;
            /** Format: date-time */
            occurredAt: string;
            outcome: string;
            requestId: string | null;
            roleLabel: string | null;
            sessionId: string | null;
            targetId: string | null;
            targetLabel: string | null;
            targetType: string | null;
        };
        "com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter": {
            actorId?: string | null;
            from?: string | null;
            to?: string | null;
        };
        "com.everhaven.wms.system.enterprise.EnterpriseProfileService.Change": {
            name: string;
            shortName?: string | null;
            version: string;
        };
        "com.everhaven.wms.system.enterprise.EnterpriseProfileService.View": {
            displayName: string;
            name: string | null;
            shortName: string | null;
            version: string;
        };
        "com.everhaven.wms.system.i18n.dto.DirectorySearch": {
            keyword?: string | null;
            messageKeySearch?: boolean | null;
            targetLocale?: string | null;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementRequests.CreateMessage": {
            context?: string | null;
            enabled?: boolean | null;
            messageKey: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementRequests.FindDuplicates": {
            messageText: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementRequests.RestoreTranslation": {
            expectedVersion: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementRequests.SaveTranslation": {
            expectedVersion: string;
            messageText: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementRequests.UpdateMessage": {
            context?: string | null;
            enabled: boolean;
            expectedVersion: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail": {
            context: string | null;
            enabled: boolean;
            messageKey: string;
            translations: components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementResponses.Translation"][];
            version: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary": {
            context: string | null;
            enabled: boolean;
            messageKey: string;
            sourceLocale: string | null;
            sourceText: string | null;
            targetText: string | null;
            version: string;
        };
        "com.everhaven.wms.system.i18n.dto.I18nManagementResponses.Translation": {
            localeCode: string;
            messageText: string;
        };
        "com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.CreateLocale": {
            defaultLocale?: boolean | null;
            displayName: string;
            enabled?: boolean | null;
            localeCode: string;
            nativeName: string;
            sortOrder?: number | null;
        };
        "com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.UpdateLocale": {
            defaultLocale: boolean;
            displayName: string;
            enabled: boolean;
            expectedVersion: string;
            nativeName: string;
            /** Format: int32 */
            sortOrder: number;
        };
        "com.everhaven.wms.system.i18n.dto.LocaleResponse": {
            defaultLocale: boolean;
            displayName: string;
            enabled: boolean;
            id: string;
            localeCode: string;
            nativeName: string;
            /** Format: int32 */
            sortOrder: number;
            version: string;
        };
        "com.everhaven.wms.system.i18n.service.I18nRuntimeResources.Language": {
            defaultLocale: boolean;
            displayName: string;
            localeCode: string;
            nativeName: string;
            /** Format: int32 */
            sortOrder: number;
        };
        "com.everhaven.wms.system.preferences.dto.PreferenceModels.Change": {
            expectedVersion?: string | null;
            inherit?: ("locale" | "timeZone" | "dateFormat" | "timeFormat" | "numberFormat" | "theme" | "density" | "defaultPageSize")[] | null;
            values?: components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Values"] | null;
        };
        "com.everhaven.wms.system.preferences.dto.PreferenceModels.Options": {
            dateFormats: string[];
            densities: string[];
            locales: string[];
            numberFormats: string[];
            pageSizes: number[];
            themes: string[];
            timeFormats: string[];
            timeZones: string[];
        };
        "com.everhaven.wms.system.preferences.dto.PreferenceModels.Reset": {
            expectedVersion?: string | null;
        };
        "com.everhaven.wms.system.preferences.dto.PreferenceModels.Startup": {
            locale: string;
            theme: string;
        };
        "com.everhaven.wms.system.preferences.dto.PreferenceModels.Values": {
            dateFormat?: string | null;
            defaultPageSize?: number | null;
            density?: string | null;
            locale?: string | null;
            numberFormat?: string | null;
            theme?: string | null;
            timeFormat?: string | null;
            timeZone?: string | null;
        };
        "com.everhaven.wms.system.preferences.dto.PreferenceModels.View": {
            effective: components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Values"];
            overrides: components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Values"];
            version: string | null;
        };
    };
    responses: never;
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    post_auth_admin_authorization_history_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_login_history_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Filter"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_management_history_page: {
        parameters: {
            query?: {
                eventType?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_permissions: {
        parameters: {
            query?: {
                assignableOnly?: boolean;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthRoleModels.PermissionView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_roles: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_roles: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.CreateRole"];
            };
        };
        responses: {
            /** @description 业务拒绝 */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description Created */
            201: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_roles_roleId: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                roleId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_auth_admin_roles_roleId: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                roleId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.UpdateRole"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_auth_admin_roles_roleId_enabled: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                roleId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthRoleModels.SetRoleEnabled"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_users: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAdminRequests.CreateAccount"];
            };
        };
        responses: {
            /** @description 业务拒绝 */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description Created */
            201: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthAccountView"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_users_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthAccountPageParams"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthAccountView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_users_id: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthAccountView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    patch_auth_admin_users_id: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAdminRequests.UpdateProfile"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthAccountView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_auth_admin_users_id_enabled: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAdminRequests.SetEnabled"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthAccountView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_users_id_password_reset: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAdminRequests.ResetPassword"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_auth_admin_users_id_profile: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthAdminRequests.SaveProfile"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthAccountView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_users_userId_effective_permissions: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListJava.lang.String"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_users_userId_roles: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthRoleModels.RoleView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_auth_admin_users_userId_roles_roleId: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
                roleId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    delete_auth_admin_users_userId_roles_roleId: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
                roleId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_users_userId_sessions_page: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Filter"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_admin_users_userId_sessions_revocations_commandId: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
                commandId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_users_userId_sessions_revoke_all: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.RevokeAll"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_admin_users_userId_sessions_sessionId_revoke: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: string;
                sessionId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revoke"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_login: {
        parameters: {
            query?: never;
            header: {
                "X-WMS-CSRF": "1";
            };
            path?: never;
            cookie?: {
                /** @description 由浏览器管理的 HttpOnly 会话凭据 */
                WMS_REFRESH?: string;
            };
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthLoginRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    /** @description 认证成功后签发、轮换或清除 Web 会话 Cookie */
                    "Set-Cookie"?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthLoginResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 凭据无效 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 浏览器请求来源无效或缺少 CSRF 请求头 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 认证请求受限 */
            429: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_logout: {
        parameters: {
            query?: never;
            header: {
                "X-WMS-CSRF": "1";
            };
            path?: never;
            cookie?: {
                /** @description 由浏览器管理的 HttpOnly 会话凭据 */
                WMS_REFRESH?: string;
            };
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    /** @description 认证成功后签发、轮换或清除 Web 会话 Cookie */
                    "Set-Cookie"?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 凭据无效 */
            401: {
                headers: {
                    /** @description 清除无效 Web 会话 Cookie */
                    "Set-Cookie": string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 浏览器请求来源无效或缺少 CSRF 请求头 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthCurrentUserView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_me_account: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    patch_auth_me_account: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.UpdateContact"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_me_account_password: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.ChangePassword"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_auth_me_menus: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.auth.dto.AuthMenuModels.MenuView"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_password_complete: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.auth.controller.AuthController.CompletePassword"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 凭据无效 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 认证请求受限 */
            429: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_auth_refresh: {
        parameters: {
            query?: never;
            header: {
                "X-WMS-CSRF": "1";
            };
            path?: never;
            cookie?: {
                /** @description 由浏览器管理的 HttpOnly 会话凭据 */
                WMS_REFRESH?: string;
            };
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    /** @description 认证成功后签发、轮换或清除 Web 会话 Cookie */
                    "Set-Cookie"?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.auth.dto.AuthLoginResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 凭据无效 */
            401: {
                headers: {
                    /** @description 清除无效 Web 会话 Cookie */
                    "Set-Cookie": string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 浏览器请求来源无效或缺少 CSRF 请求头 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_locales: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.i18n.dto.LocaleResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_i18n_locales: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.CreateLocale"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.LocaleResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_i18n_locales_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.i18n.dto.DirectorySearch"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.LocaleResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_locales_id: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.LocaleResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_i18n_locales_id: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.UpdateLocale"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.LocaleResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    delete_i18n_locales_id: {
        parameters: {
            query: {
                expectedVersion: string;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_messages: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_i18n_messages: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementRequests.CreateMessage"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_i18n_messages_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.system.i18n.dto.DirectorySearch"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_messages_messageKey: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                messageKey: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_i18n_messages_messageKey: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                messageKey: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementRequests.UpdateMessage"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_i18n_messages_messageKey_translations_localeCode: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                messageKey: string;
                localeCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementRequests.SaveTranslation"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_i18n_messages_messageKey_translations_localeCode_duplicates: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                messageKey: string;
                localeCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementRequests.FindDuplicates"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListJava.lang.String"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_i18n_messages_messageKey_translations_localeCode_restore_standard: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                messageKey: string;
                localeCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.i18n.dto.I18nManagementRequests.RestoreTranslation"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 消息不存在 */
            404: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 消息或版本冲突 */
            409: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_runtime_bootstrap: {
        parameters: {
            query?: {
                locale?: string;
            };
            header?: {
                "If-None-Match"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "Cache-Control"?: string;
                    ETag?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.i18n.model.I18nBundle"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 资源未变化 */
            304: {
                headers: {
                    "Cache-Control"?: string;
                    ETag?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_runtime_bundle: {
        parameters: {
            query?: {
                locale?: string;
            };
            header?: {
                "If-None-Match"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "Cache-Control"?: string;
                    ETag?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.i18n.model.I18nBundle"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 资源未变化 */
            304: {
                headers: {
                    "Cache-Control"?: string;
                    ETag?: string;
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_i18n_runtime_locales: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.util.ListCom.everhaven.wms.system.i18n.service.I18nRuntimeResources.Language"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_masterdata_units_commands_requestId: {
        parameters: {
            query: {
                operation: string;
            };
            header?: never;
            path: {
                requestId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.CommandResult"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_masterdata_units_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomModels.Search"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_masterdata_units_preview_conversion: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.Convert"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.Conversion"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_masterdata_units_preview_quantity: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.CheckQuantity"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.QuantityCheck"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_masterdata_units_save: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.masterdata.dto.UomModels.Save"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_masterdata_units_id: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_masterdata_units_id_actions_action: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                action: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.Command"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.Receipt"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_masterdata_units_id_dependencies: {
        parameters: {
            query: {
                action: string;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.Dependencies"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_masterdata_units_id_history_page: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_system_enterprise: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.enterprise.EnterpriseProfileService.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    put_system_enterprise: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.enterprise.EnterpriseProfileService.Change"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.enterprise.EnterpriseProfileService.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_system_preferences_defaults: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    patch_system_preferences_defaults: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Change"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_system_preferences_me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    patch_system_preferences_me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Change"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_system_preferences_me_reset: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.system.preferences.dto.PreferenceModels.Reset"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.View"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_system_preferences_options: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.Options"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_system_preferences_startup: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.system.preferences.dto.PreferenceModels.Startup"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_uom_category_commands_requestId: {
        parameters: {
            query: {
                operation: string;
            };
            header?: never;
            path: {
                requestId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.CommandResult"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_uom_category_page: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomCategoryPageParams"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_uom_category_save: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.masterdata.dto.UomCategorySaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_uom_category_id: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomCategoryResponse"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    delete_uom_category_id: {
        parameters: {
            query?: {
                expectedRevision?: number;
            };
            header?: {
                "Idempotency-Key"?: string;
                "X-Uom-Reason"?: string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultJava.lang.Void"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_uom_category_id_actions_action: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                action: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.wms.masterdata.dto.UomOperations.Command"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.Receipt"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    get_uom_category_id_dependencies: {
        parameters: {
            query: {
                action: string;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.wms.masterdata.dto.UomOperations.Dependencies"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
    post_uom_category_id_history_page: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["com.everhaven.core.entity.PageQueryCom.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["com.everhaven.core.entity.ResultCom.everhaven.core.entity.PageResultCom.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry"] | components["schemas"]["WmsFailure"];
                };
            };
            /** @description 请求解析或绑定失败 */
            400: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
            /** @description 缺少有效会话 */
            401: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 权限不足 */
            403: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 内部错误 */
            500: {
                headers: {
                    "X-Request-Id": string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["WmsFailure"];
                };
            };
        };
    };
}
