CREATE TABLE i18n_locale (
    locale_code varchar(35) PRIMARY KEY,
    display_name varchar(100) NOT NULL,
    enabled boolean NOT NULL DEFAULT true,
    is_default boolean NOT NULL DEFAULT false,
    sort_order integer NOT NULL DEFAULT 0,
    CONSTRAINT ck_i18n_default_locale_enabled CHECK (NOT is_default OR enabled)
);

CREATE UNIQUE INDEX uq_i18n_default_locale ON i18n_locale (is_default) WHERE is_default;

CREATE TABLE i18n_message (
    message_key varchar(160) PRIMARY KEY,
    context varchar(1000),
    enabled boolean NOT NULL DEFAULT true,
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT ck_i18n_message_version CHECK (version >= 0)
);

CREATE TABLE i18n_translation (
    message_key varchar(160) NOT NULL REFERENCES i18n_message (message_key),
    locale_code varchar(35) NOT NULL REFERENCES i18n_locale (locale_code),
    message_text varchar(4096) NOT NULL,
    CONSTRAINT pk_i18n_translation PRIMARY KEY (message_key, locale_code),
    CONSTRAINT ck_i18n_translation_text CHECK (btrim(message_text) <> '')
);

INSERT INTO i18n_locale (locale_code, display_name, is_default, sort_order) VALUES
    ('zh-CN', '简体中文', true, 10),
    ('en-US', 'English (United States)', false, 20);

INSERT INTO i18n_message (message_key, context) VALUES
    ('wms.uom_category.not_found', '按 ID 查询计量单位分类时，分类不存在');

INSERT INTO i18n_translation (message_key, locale_code, message_text) VALUES
    ('wms.uom_category.not_found', 'zh-CN', '计量单位分类不存在'),
    ('wms.uom_category.not_found', 'en-US', 'Unit of measure category not found');
