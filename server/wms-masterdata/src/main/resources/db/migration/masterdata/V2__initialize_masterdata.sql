-- 主数据模块初始化。包含计量单位分类及编码唯一约束。
-- 基线对应历史 SQL 执行至 V20261213_10 后的空库结构与预置数据。

CREATE TABLE uom_category (
    id bigint NOT NULL,
    code character varying(255) NOT NULL,
    name character varying(255) NOT NULL,
    revision integer NOT NULL
);

COMMENT ON TABLE uom_category IS 'WMS 计量单位分类目录';
COMMENT ON COLUMN uom_category.id IS '计量单位分类主键';
COMMENT ON COLUMN uom_category.code IS '分类的业务编码';
COMMENT ON COLUMN uom_category.name IS '分类的显示名称';
COMMENT ON COLUMN uom_category.revision IS '分类修改的乐观锁版本';

ALTER TABLE ONLY uom_category
    ADD CONSTRAINT uom_category_pkey PRIMARY KEY (id);

ALTER TABLE ONLY uom_category
    ADD CONSTRAINT uq_uom_category_code UNIQUE (code);
