-- 从最初以业务键关联的结构迁移到当前实体使用的数字主键。
-- 已具有三表数字主键的部署保留现有数据及主键，由 JPA 校验其列结构。
DO $migration$
DECLARE
    identity_columns integer;
BEGIN
    SELECT count(*) INTO identity_columns
    FROM information_schema.columns
    WHERE table_schema = current_schema() AND column_name = 'id'
      AND table_name IN ('i18n_locale', 'i18n_message', 'i18n_translation');

    IF identity_columns = 3 THEN
        RETURN;
    ELSIF identity_columns <> 0 THEN
        RAISE EXCEPTION '国际化表主键结构部分升级，请先核对三张表的实际结构';
    END IF;

    ALTER TABLE i18n_locale
        ADD COLUMN id bigint,
        ADD COLUMN native_name varchar(100),
        ADD COLUMN revision bigint NOT NULL DEFAULT 1,
        ADD COLUMN deleted boolean NOT NULL DEFAULT FALSE,
        ADD COLUMN created_by varchar(128) NOT NULL DEFAULT 'SYSTEM',
        ADD COLUMN created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
        ADD COLUMN updated_by varchar(128) NOT NULL DEFAULT 'SYSTEM',
        ADD COLUMN updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP;
    ALTER TABLE i18n_message ADD COLUMN id bigint;
    ALTER TABLE i18n_translation ADD COLUMN id bigint, ADD COLUMN message_id bigint, ADD COLUMN locale_id bigint;

    -- 原记录没有数字 ID，按稳定的旧键顺序分配低位正整数。
    UPDATE i18n_locale l SET id = old.id, native_name = l.display_name
    FROM (SELECT locale_code, row_number() OVER (ORDER BY locale_code) AS id FROM i18n_locale) old
    WHERE old.locale_code = l.locale_code;
    UPDATE i18n_message m SET id = old.id
    FROM (SELECT message_key, row_number() OVER (ORDER BY message_key) AS id FROM i18n_message) old
    WHERE old.message_key = m.message_key;
    WITH old_translations AS (
        SELECT t.message_key, t.locale_code, m.id AS message_id, l.id AS locale_id,
               row_number() OVER (ORDER BY t.message_key, t.locale_code) AS id
        FROM i18n_translation t
        JOIN i18n_message m USING (message_key)
        JOIN i18n_locale l USING (locale_code)
    )
    UPDATE i18n_translation t SET id = old.id, message_id = old.message_id, locale_id = old.locale_id
    FROM old_translations old WHERE old.message_key = t.message_key AND old.locale_code = t.locale_code;

    ALTER TABLE i18n_translation
        ALTER COLUMN id SET NOT NULL,
        ALTER COLUMN message_id SET NOT NULL,
        ALTER COLUMN locale_id SET NOT NULL,
        DROP CONSTRAINT pk_i18n_translation,
        DROP CONSTRAINT i18n_translation_message_key_fkey,
        DROP CONSTRAINT i18n_translation_locale_code_fkey,
        ADD CONSTRAINT pk_i18n_translation PRIMARY KEY (id),
        ADD CONSTRAINT uq_i18n_translation_message_locale UNIQUE (message_id, locale_id);
    -- 旧关联已完整回填为数字 ID，移除冗余的旧关联列。
    ALTER TABLE i18n_translation DROP COLUMN message_key, DROP COLUMN locale_code;

    ALTER TABLE i18n_locale
        ALTER COLUMN native_name SET NOT NULL,
        DROP CONSTRAINT i18n_locale_pkey,
        ADD CONSTRAINT pk_i18n_locale PRIMARY KEY (id),
        ADD CONSTRAINT uq_i18n_locale_code UNIQUE (locale_code),
        ALTER COLUMN created_by DROP DEFAULT,
        ALTER COLUMN created_at DROP DEFAULT,
        ALTER COLUMN updated_by DROP DEFAULT,
        ALTER COLUMN updated_at DROP DEFAULT;
    ALTER TABLE i18n_message
        DROP CONSTRAINT i18n_message_pkey,
        ADD CONSTRAINT pk_i18n_message PRIMARY KEY (id),
        ADD CONSTRAINT uq_i18n_message_key UNIQUE (message_key);
    ALTER TABLE i18n_message RENAME COLUMN enabled TO enable;
    ALTER TABLE i18n_message RENAME COLUMN version TO revision;
END
$migration$;

COMMENT ON COLUMN i18n_locale.id IS '语言记录主键，初始数据在迁移时回填';
COMMENT ON COLUMN i18n_message.id IS '消息记录主键，消息键保持业务唯一';
COMMENT ON COLUMN i18n_translation.message_id IS '同一国际化聚合中的消息 ID';
COMMENT ON COLUMN i18n_translation.locale_id IS '译文所属的语言 ID';
