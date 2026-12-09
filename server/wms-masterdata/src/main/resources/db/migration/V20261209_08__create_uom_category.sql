CREATE TABLE IF NOT EXISTS uom_category (
    id       bigint PRIMARY KEY,
    code     varchar(255) NOT NULL,
    name     varchar(255) NOT NULL,
    revision integer NOT NULL
);

COMMENT ON TABLE uom_category IS 'WMS 计量单位分类目录';
COMMENT ON COLUMN uom_category.id IS '计量单位分类主键';
COMMENT ON COLUMN uom_category.code IS '分类的业务编码';
COMMENT ON COLUMN uom_category.name IS '分类的显示名称';
COMMENT ON COLUMN uom_category.revision IS '分类修改的乐观锁版本';
