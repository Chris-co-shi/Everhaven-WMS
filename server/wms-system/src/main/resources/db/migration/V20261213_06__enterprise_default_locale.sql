-- 现有显式企业默认值优先；缺少显式选择时固化目录当前默认值。
DO $$
DECLARE
    chosen varchar(35);
BEGIN
    SELECT locale INTO chosen FROM system_preference WHERE user_id IS NULL FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Missing system preference singleton';
    END IF;
    LOCK TABLE i18n_locale IN SHARE ROW EXCLUSIVE MODE;
    IF chosen IS NULL THEN
        SELECT locale_code INTO STRICT chosen FROM i18n_locale WHERE is_default AND enabled AND NOT deleted;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM i18n_locale WHERE locale_code = chosen AND enabled AND NOT deleted) THEN
        RAISE EXCEPTION 'Existing enterprise default locale is unavailable: %', chosen;
    END IF;
    UPDATE i18n_locale SET is_default = false, revision = revision + 1,
            updated_by = 'SYSTEM', updated_at = CURRENT_TIMESTAMP
    WHERE is_default AND locale_code <> chosen;
    UPDATE i18n_locale SET is_default = true, revision = revision + 1,
            updated_by = 'SYSTEM', updated_at = CURRENT_TIMESTAMP
    WHERE NOT is_default AND locale_code = chosen;
    UPDATE system_preference SET locale = chosen, version = version + 1,
            updated_by = 'SYSTEM', updated_at = CURRENT_TIMESTAMP
    WHERE user_id IS NULL AND locale IS DISTINCT FROM chosen;
END $$;

INSERT INTO i18n_message (id, message_key, context, enable, revision)
VALUES (-4427, 'system.locales.critical_messages_missing', '启用语言前的必要文案检查', true, 1)
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT tr.id, m.id, l.id, tr.value
FROM i18n_message m
CROSS JOIN (VALUES
    (-44271, 'zh-CN', '请先补齐登录、改密和关键安全文案，再启用语言'),
    (-44272, 'en-US', 'Complete the sign-in, password change and essential security translations before enabling the language')
) AS tr(id, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
WHERE m.message_key = 'system.locales.critical_messages_missing'
ON CONFLICT (message_id, locale_id) DO NOTHING;
