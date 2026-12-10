-- 保证分类编码的最终唯一性；与应用层精确编码比较保持一致。
-- PostgreSQL 在添加约束时检查存量重复，失败则回滚；不得自动删除或合并分类。
-- 升级前停止相关写入并检查：SELECT code, count(*) FROM uom_category GROUP BY code HAVING count(*) > 1;
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'uom_category'::regclass
          AND conname = 'uq_uom_category_code'
    ) THEN
        ALTER TABLE uom_category ADD CONSTRAINT uq_uom_category_code UNIQUE (code);
    END IF;
END
$$;
