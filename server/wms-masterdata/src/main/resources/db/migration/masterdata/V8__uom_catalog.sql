-- PostgreSQL 在同一事务内停止于冲突点，保留原编码和版本。
DO $$
DECLARE
    invalid_ids text;
BEGIN
    SELECT string_agg(id::text, ',' ORDER BY id) INTO invalid_ids
      FROM uom_category
     WHERE code ~ '^[[:space:]]*$' OR name ~ '^[[:space:]]*$' OR revision < 0
        OR lower(code) IN (SELECT lower(code) FROM uom_category GROUP BY lower(code) HAVING count(*) > 1);
    IF invalid_ids IS NOT NULL THEN
        RAISE EXCEPTION 'MD-S1 分类存量预检失败，待核对 ID [%]', invalid_ids;
    END IF;
END $$;

ALTER TABLE uom_category
    ADD COLUMN status varchar(32) NOT NULL DEFAULT 'ENABLED' CHECK (status IN ('ENABLED', 'DISABLED', 'VOID')),
    ADD COLUMN usage_unverified boolean NOT NULL DEFAULT true;
ALTER TABLE uom_category ALTER COLUMN usage_unverified SET DEFAULT false;
CREATE UNIQUE INDEX uq_uom_category_code_key ON uom_category (lower(code));
COMMENT ON COLUMN uom_category.status IS '生命周期状态';
COMMENT ON COLUMN uom_category.usage_unverified IS '旧分类历史使用待核实，阻止改码和删除';

CREATE TABLE md_uom (
    id bigint PRIMARY KEY,
    category_id bigint NOT NULL REFERENCES uom_category(id) ON DELETE RESTRICT,
    code varchar(255) NOT NULL,
    name varchar(255) NOT NULL,
    symbol varchar(32),
    status varchar(32) NOT NULL CHECK (status IN ('ENABLED', 'DISABLED', 'VOID')),
    revision integer NOT NULL,
    default_scale smallint NOT NULL CHECK (default_scale BETWEEN 0 AND 12),
    is_reference boolean NOT NULL,
    ref_num bigint,
    ref_den bigint,
    CHECK ((ref_num IS NULL AND ref_den IS NULL) OR
           (ref_num IS NOT NULL AND ref_den IS NOT NULL
            AND ref_num BETWEEN 1 AND 999999999999999999 AND ref_den BETWEEN 1 AND 999999999999999999)),
    CHECK (NOT is_reference OR (ref_num IS NOT NULL AND ref_den IS NOT NULL AND ref_num = 1 AND ref_den = 1))
);
CREATE UNIQUE INDEX uq_md_uom_code_key ON md_uom (lower(code));
CREATE UNIQUE INDEX uq_md_uom_reference ON md_uom (category_id) WHERE is_reference AND status <> 'VOID';
COMMENT ON TABLE md_uom IS '企业计量单位目录';
COMMENT ON COLUMN md_uom.id IS '计量单位雪花主键';
COMMENT ON COLUMN md_uom.category_id IS '所属计量维度';
COMMENT ON COLUMN md_uom.code IS '业务编码原文';
COMMENT ON COLUMN md_uom.name IS '显示名称';
COMMENT ON COLUMN md_uom.symbol IS '计量符号';
COMMENT ON COLUMN md_uom.status IS '单位自身生命周期状态';
COMMENT ON COLUMN md_uom.revision IS '并发修改版本';
COMMENT ON COLUMN md_uom.default_scale IS '默认业务小数位';
COMMENT ON COLUMN md_uom.is_reference IS '是否为本维度的通用基准';
COMMENT ON COLUMN md_uom.ref_num IS '单位对基准的直接比值分子';
COMMENT ON COLUMN md_uom.ref_den IS '单位对基准的直接比值分母';
