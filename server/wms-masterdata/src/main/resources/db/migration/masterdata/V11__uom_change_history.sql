CREATE TABLE md_uom_change_event (
    id bigint PRIMARY KEY,
    object_type varchar(16) NOT NULL,
    object_id bigint,
    actor_id varchar(32) NOT NULL,
    occurred_at timestamptz NOT NULL,
    action varchar(16) NOT NULL,
    reason varchar(500),
    before_data jsonb,
    after_data jsonb,
    result varchar(64) NOT NULL,
    request_id uuid NOT NULL,
    correlation_id uuid NOT NULL,
    payload_hash varchar(64),
    response_data jsonb,
    CHECK (result <> 'success' OR object_id IS NOT NULL)
);
CREATE UNIQUE INDEX uq_md_uom_receipt ON md_uom_change_event (actor_id, object_type, action, request_id)
    WHERE result = 'success';
CREATE INDEX ix_md_uom_object_history ON md_uom_change_event (object_type, object_id, occurred_at DESC, id DESC);

COMMENT ON TABLE md_uom_change_event IS '计量目录领域事件，保留删除档案的对象标识和成功命令回执';
COMMENT ON COLUMN md_uom_change_event.id IS '领域事件雪花标识';
COMMENT ON COLUMN md_uom_change_event.object_type IS '分类或单位';
COMMENT ON COLUMN md_uom_change_event.object_id IS '操作时的档案 ID，创建失败时可能未知';
COMMENT ON COLUMN md_uom_change_event.actor_id IS '已认证的操作用户 ID';
COMMENT ON COLUMN md_uom_change_event.occurred_at IS '事件发生时间';
COMMENT ON COLUMN md_uom_change_event.action IS '保存或生命周期动作';
COMMENT ON COLUMN md_uom_change_event.reason IS '成功生命周期命令的业务原因';
COMMENT ON COLUMN md_uom_change_event.before_data IS '目录字段原始快照';
COMMENT ON COLUMN md_uom_change_event.after_data IS '目录字段变更后快照';
COMMENT ON COLUMN md_uom_change_event.result IS '稳定结果码，失败时不返回内部异常';
COMMENT ON COLUMN md_uom_change_event.request_id IS '用于命令回执的客户端标识';
COMMENT ON COLUMN md_uom_change_event.correlation_id IS '用于联查的 HTTP 问题编号';
COMMENT ON COLUMN md_uom_change_event.payload_hash IS '用于拒绝同一请求标识承载不同内容的摘要';
COMMENT ON COLUMN md_uom_change_event.response_data IS '仅供原操作者重放成功回执';
