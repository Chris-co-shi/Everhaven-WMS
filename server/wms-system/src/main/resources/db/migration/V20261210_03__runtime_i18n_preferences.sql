-- 阶段 4，要求阶段 3 的 V20261210_02 已执行。升级前备份；执行失败回滚事务。
-- 已提交的升级如需撤回，在停写后根据升级前备份恢复。
BEGIN;

CREATE TABLE IF NOT EXISTS system_preference (
    id bigint PRIMARY KEY,
    user_id bigint REFERENCES auth_user (id),
    version bigint NOT NULL DEFAULT 0 CHECK (version >= 0),
    locale varchar(35),
    time_zone varchar(80),
    date_format varchar(16),
    time_format varchar(16),
    number_format varchar(16),
    theme varchar(16),
    density varchar(16),
    default_page_size integer,
    created_at timestamptz NOT NULL,
    created_by varchar(128) NOT NULL,
    updated_at timestamptz NOT NULL,
    updated_by varchar(128) NOT NULL,
    CONSTRAINT uq_system_preference_owner UNIQUE NULLS NOT DISTINCT (user_id)
);
COMMENT ON TABLE system_preference IS '系统默认值与用户覆盖；用户为空表示系统单例，字段为空表示继承';
INSERT INTO system_preference (id, created_at, created_by, updated_at, updated_by)
VALUES (-401, CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM')
ON CONFLICT (user_id) DO NOTHING;

-- 仅首次引入权限时授予管理员，重跑保留撤权结果。
WITH new_permission AS (
    INSERT INTO auth_permission (id, code, name, scope, api_assignable)
    VALUES (-401, 'system:preferences:manage', '维护系统默认偏好', 'GLOBAL', true)
    ON CONFLICT (code) DO NOTHING
    RETURNING id, scope
)
INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT r.id, p.id, p.scope FROM auth_role r
JOIN new_permission p ON p.scope = r.scope
WHERE r.code = 'SYSTEM_ADMIN';

CREATE TEMP TABLE stage4_ui_text (
    seed_id bigint PRIMARY KEY, key varchar(160), zh text, en text
) ON COMMIT DROP;
-- 来自原 Web 文案及本阶段偏好界面。仅补充缺失消息和译文。
INSERT INTO stage4_ui_text VALUES
    (-4100, 'navigation.administration', '系统设置', 'Administration'),
    (-4101, 'navigation.menus', '菜单管理', 'Menus'),
    (-4102, 'menu.create', '新建菜单', 'Create menu'),
    (-4103, 'menu.edit', '编辑菜单', 'Edit menu'),
    (-4104, 'menu.title', '菜单标题', 'Title'),
    (-4105, 'menu.code', '菜单编码', 'Code'),
    (-4106, 'menu.parent', '上级分组', 'Parent group'),
    (-4107, 'menu.route', '绑定路由', 'Route'),
    (-4108, 'menu.order', '排序', 'Sort order'),
    (-4109, 'menu.state', '状态', 'Status'),
    (-4110, 'menu.visible', '可见', 'Visible'),
    (-4111, 'menu.hidden', '隐藏', 'Hidden'),
    (-4112, 'menu.messagekey', '消息键', 'Message key'),
    (-4113, 'menu.type', '菜单类型', 'Type'),
    (-4114, 'menu.group', '分组', 'Group'),
    (-4115, 'menu.page', '页面', 'Page'),
    (-4116, 'menu.root', '顶层', 'Top level'),
    (-4117, 'menu.icon', '图标', 'Icon'),
    (-4118, 'menu.permission', '附加权限编码', 'Additional permission code'),
    (-4119, 'menu.messagehelp', '标题使用已启用的消息键。页面菜单需选择已注册的路由。', 'Use an enabled message key as the title. Select a registered route for page menus.'),
    (-4120, 'navigation.system', '系统管理', 'System'),
    (-4121, 'navigation.languages', '语言管理', 'Languages'),
    (-4122, 'navigation.messages', '消息与译文', 'Messages and translations'),
    (-4123, 'navigation.notfound', '页面未找到', 'Page not found'),
    (-4124, 'navigation.signin', '登录', 'Sign in'),
    (-4125, 'navigation.skip', '跳到主内容', 'Skip to content'),
    (-4126, 'navigation.sidebar', '应用侧栏', 'Application sidebar'),
    (-4127, 'navigation.main', '主导航', 'Main navigation'),
    (-4128, 'navigation.expand', '展开导航', 'Expand navigation'),
    (-4129, 'navigation.collapse', '折叠导航', 'Collapse navigation'),
    (-4130, 'navigation.open', '打开主导航', 'Open navigation'),
    (-4131, 'navigation.close', '关闭主导航', 'Close navigation'),
    (-4132, 'theme.mode', '主题模式', 'Appearance'),
    (-4133, 'theme.light', '亮色', 'Light'),
    (-4134, 'theme.dark', '暗色', 'Dark'),
    (-4135, 'theme.system', '系统', 'System'),
    (-4136, 'locale.mode', '界面语言', 'Language'),
    (-4137, 'common.loading', '正在加载…', 'Loading…'),
    (-4138, 'common.saving', '正在保存…', 'Saving…'),
    (-4139, 'common.nomatches', '没有匹配的记录。', 'No matching records.'),
    (-4140, 'common.empty', '暂无记录。', 'No records yet.'),
    (-4141, 'common.refresh', '刷新', 'Refresh'),
    (-4142, 'common.reload', '重新读取', 'Reload'),
    (-4143, 'common.create', '新建', 'Create'),
    (-4144, 'common.edit', '编辑', 'Edit'),
    (-4145, 'common.view', '查看', 'View'),
    (-4146, 'common.save', '保存', 'Save'),
    (-4147, 'common.cancel', '取消', 'Cancel'),
    (-4148, 'common.close', '关闭', 'Close'),
    (-4149, 'common.delete', '删除', 'Delete'),
    (-4150, 'common.enabled', '启用', 'Enabled'),
    (-4151, 'common.disabled', '停用', 'Disabled'),
    (-4152, 'common.search', '搜索', 'Search'),
    (-4153, 'common.previous', '上一页', 'Previous'),
    (-4154, 'common.next', '下一页', 'Next'),
    (-4155, 'common.page', '第 {0} / {1} 页', 'Page {0} of {1}'),
    (-4156, 'common.actions', '操作', 'Actions'),
    (-4157, 'common.version', '版本', 'Version'),
    (-4158, 'common.saved', '已保存。', 'Saved.'),
    (-4159, 'common.deleted', '已删除。', 'Deleted.'),
    (-4160, 'common.versionconflict', '内容已被修改。请重新读取详情，核对最新版本后再保存。', 'This record changed. Reload and review the latest version before saving.'),
    (-4161, 'common.unknownwrite', '无法确认写入结果。请关闭编辑窗口并重新读取记录核对，避免重复提交。', 'The write outcome is unknown. Close the editor and reload the record before making another change.'),
    (-4162, 'common.requestfailed', '请求失败，请稍后重试。', 'The request failed. Please try again.'),
    (-4163, 'common.authentication', '请先登录或重新登录。', 'Sign in to continue.'),
    (-4164, 'common.forbidden', '当前账号没有此操作权限。', 'Your account cannot perform this action.'),
    (-4165, 'common.notfound', '记录不存在或已删除。', 'The record no longer exists.'),
    (-4166, 'common.invalidinput', '请检查输入内容。', 'Check the fields and try again.'),
    (-4167, 'common.required', '请填写此字段。', 'This field is required.'),
    (-4168, 'auth.layout.herotitle', '仓储管理工作台', 'Warehouse management workspace'),
    (-4169, 'auth.layout.herodescription', '在一个入口管理仓储业务与系统配置。', 'Manage warehouse operations and system settings in one place.'),
    (-4170, 'auth.login.welcome', '欢迎登录', 'Welcome back'),
    (-4171, 'auth.login.description', '使用你的 WMS 账号进入工作台。', 'Sign in with your WMS account.'),
    (-4172, 'auth.login.changedescription', '使用管理员发放的临时密码设置新密码。', 'Use the temporary password issued by your administrator to set a new password.'),
    (-4173, 'auth.login.usernameplaceholder', '请输入用户名', 'Enter your username'),
    (-4174, 'auth.login.passwordplaceholder', '请输入密码', 'Enter your password'),
    (-4175, 'auth.login.passwordcasesensitive', '区分大小写', 'Case-sensitive'),
    (-4176, 'auth.login.usernamerequired', '请输入用户名。', 'Enter your username.'),
    (-4177, 'auth.login.usernametoolong', '用户名不能超过 64 个字符。', 'Enter a username of 64 characters or fewer.'),
    (-4178, 'auth.login.passwordrequired', '请输入密码。', 'Enter your password.'),
    (-4179, 'auth.login.newpasswordlength', '新密码须为 15 至 128 个字符。', 'Use 15 to 128 characters for the new password.'),
    (-4180, 'auth.username', '用户名', 'Username'),
    (-4181, 'auth.password', '密码', 'Password'),
    (-4182, 'auth.signout', '退出登录', 'Sign out'),
    (-4183, 'auth.logoutunconfirmed', '已退出此页面，服务端会话的撤销结果暂时无法确认。', 'You are signed out of this page. Server-side revocation could not be confirmed.'),
    (-4184, 'auth.temporarypassword', '临时密码', 'Temporary password'),
    (-4185, 'auth.newpassword', '新密码', 'New password'),
    (-4186, 'auth.changepassword', '完成临时改密', 'Change temporary password'),
    (-4187, 'auth.backtosignin', '返回登录', 'Back to sign in'),
    (-4188, 'auth.changed', '密码已修改，请使用新密码登录。', 'Password changed. Sign in with your new password.'),
    (-4189, 'system.description', '管理 WMS 支持的语言、消息键和译文。', 'Manage WMS supported languages, message keys, and translations.'),
    (-4190, 'system.locales.code', '语言标签', 'Locale tag'),
    (-4191, 'system.locales.name', '显示名称', 'Display name'),
    (-4192, 'system.locales.nativename', '本地名称', 'Native name'),
    (-4193, 'system.locales.default', '默认语言', 'Default locale'),
    (-4194, 'system.locales.defaulthint', '默认语言必须启用。切换默认语言后才能停用或删除原默认语言。', 'The default locale must be enabled. Choose another default before disabling or deleting it.'),
    (-4195, 'system.locales.order', '排序', 'Sort order'),
    (-4196, 'system.locales.create', '新建语言', 'Create language'),
    (-4197, 'system.locales.edit', '语言详情', 'Language details'),
    (-4198, 'system.locales.delete', '删除语言', 'Delete language'),
    (-4199, 'system.locales.deleteconfirm', '确定删除语言 {0} 吗？', 'Delete locale {0}?'),
    (-4200, 'system.messages.key', '消息键', 'Message key'),
    (-4201, 'system.messages.context', '使用场景', 'Context'),
    (-4202, 'system.messages.create', '新建消息', 'Create message'),
    (-4203, 'system.messages.edit', '消息详情', 'Message details'),
    (-4204, 'system.messages.translations', '译文', 'Translations'),
    (-4205, 'system.messages.translation', '译文文本', 'Translation text'),
    (-4206, 'system.messages.keyhint', '支持 ASCII 字母、数字和 . _ - 分隔符，保存时转为小写。', 'Use ASCII letters, digits, and . _ - separators. Keys are saved in lowercase.'),
    (-4207, 'system.messages.texthint', '位置参数如 {0}。同一消息的各语言译文须使用一致的参数集合。', 'Use positional parameters, such as {0}. All translations of a message must use the same parameter set.'),
    (-4208, 'system.messages.duplicates', '以下消息键有相同译文：{0}', 'The following keys use the same translation: {0}'),
    (-4209, 'system.messages.continuesave', '确认保存重复译文', 'Save duplicate translation'),
    (-4210, 'system.messages.savetranslation', '保存译文', 'Save translation'),
    (-4211, 'system.messages.selectlocale', '选择语言', 'Select a locale'),
    (-4212, 'system.messages.nolocales', '请先在语言管理中启用语言。', 'Enable a language in Languages first.'),
    (-4213, 'system.common.unit', '单位', 'Unit'),
    (-4214, 'system.common.invalidquantity', '数量或单位无效。', 'Invalid quantity or unit.'),
    (-4215, 'system.common.clearselection', '清除选择', 'Clear selection'),
    (-4216, 'system.common.loadfailed', '加载失败', 'Unable to load'),
    (-4217, 'system.common.loadmore', '加载更多', 'Load more'),
    (-4218, 'system.common.loading', '正在加载…', 'Loading…'),
    (-4219, 'system.common.retry', '重试', 'Retry'),
    (-4220, 'system.common.noresults', '无匹配结果', 'No matching results'),
    (-4221, 'system.common.selectedloadfailed', '无法读取选中项', 'Unable to load selection'),
    (-4222, 'navigation.preferences', '个人设置', 'Personal settings'),
    (-4223, 'navigation.preferences-defaults', '系统默认偏好', 'System preferences'),
    (-4224, 'preferences.locale', '语言', 'Language'),
    (-4225, 'preferences.timezone', '时区', 'Time zone'),
    (-4226, 'preferences.dateformat', '日期格式', 'Date format'),
    (-4227, 'preferences.timeformat', '时间格式', 'Time format'),
    (-4228, 'preferences.numberformat', '数字格式', 'Number format'),
    (-4229, 'preferences.theme', '主题', 'Theme'),
    (-4230, 'preferences.density', '显示密度', 'Display density'),
    (-4231, 'preferences.defaultpagesize', '默认每页行数', 'Default rows per page'),
    (-4232, 'preferences.inherit', '继承默认值', 'Use default'),
    (-4233, 'preferences.reset', '恢复全部默认值', 'Restore all defaults'),
    (-4234, 'preferences.saved', '偏好已保存', 'Preferences saved'),
    (-4235, 'preferences.loadfailed', '无法读取偏好，请重试。', 'Could not load preferences. Try again.'),
    (-4236, 'preferences.option.short', '简短', 'Short'),
    (-4237, 'preferences.option.medium', '中等', 'Medium'),
    (-4238, 'preferences.option.long', '完整', 'Long'),
    (-4239, 'preferences.option.locale', '随语言', 'Use language convention'),
    (-4240, 'preferences.option.h12', '12 小时制', '12-hour'),
    (-4241, 'preferences.option.h23', '24 小时制', '24-hour'),
    (-4242, 'preferences.option.ungrouped', '无分组', 'Without grouping'),
    (-4243, 'preferences.option.compact', '紧凑', 'Compact'),
    (-4244, 'preferences.option.comfortable', '宽松', 'Comfortable'),
    (-4245, 'system.preferences.invalid', '偏好值不合法', 'Invalid preference');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT seed_id, key, 'WMS Web 界面', true, 1 FROM stage4_ui_text
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.seed_id * 10 - tr.slot, m.id, l.id, tr.value
FROM stage4_ui_text s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;

INSERT INTO system_menu (id, code, type, parent_id, message_key, route_name, permission_code,
                         icon, sort_order, visible, enabled, created_at, created_by, updated_at, updated_by)
SELECT -401, 'preferences-defaults', 'PAGE', id, 'navigation.preferences-defaults', 'preferences-defaults',
       'system:preferences:manage', 'menu', 40, true, true, CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM'
FROM system_menu WHERE code = 'administration' AND type = 'GROUP'
ON CONFLICT (code) DO NOTHING;

COMMIT;
