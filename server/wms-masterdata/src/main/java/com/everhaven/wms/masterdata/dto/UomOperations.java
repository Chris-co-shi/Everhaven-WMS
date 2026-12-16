package com.everhaven.wms.masterdata.dto;

import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.masterdata.entity.UomStatus;
import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.model.UomObjectType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_INVALID;

/** 计量目录的生命周期、依赖预检和只读历史接口。 */
public final class UomOperations {
    private UomOperations() {}

    /** @param revision 当前对象版本
     * @param reason 生命周期操作原因
     * @param requestId 客户端生成的去重标识 */
    public record Command(Integer revision, String reason, UUID requestId) {
        public void validate() {
            if (revision == null || revision < 0 || reason == null || reason.isBlank()
                    || reason.length() > 500 || requestId == null) throw new WmsException(MD_UNIT_INVALID);
        }
    }

    /** @param revision 预检时的对象版本
     * @param allowed 预检时动作能否提交
     * @param blockers 阻断原因的稳定业务码
     * @param warnings 依赖影响提示 */
    public record Dependencies(int revision, boolean allowed, List<String> blockers,
                               List<String> warnings) {}

    /** @param objectId 变更对象 ID
     * @param status 完成后的状态，删除为 null
     * @param deleted 是否删除
     * @param eventId 对应领域事件 ID */
    public record Receipt(String objectId, UomStatus status, boolean deleted, String eventId) {}

    /** @param requestId 命令请求标识
     * @param eventId 关联领域事件
     * @param objectId 对象标识
     * @param operation 所执行的领域动作
     * @param result 命令结果 */
    public record CommandResult(UUID requestId, String eventId, String objectId, UomAction operation, String result) {}

    /** @param from 起始时间（含）
     * @param to 结束时间（不含）
     * @param action 操作筛选 */
    public record HistoryFilter(OffsetDateTime from, OffsetDateTime to, UomAction action) {}

    /** @param id 对象 ID
     * @param code 原始编码
     * @param name 对象名称
     * @param revision 对象版本
     * @param status 对象自身状态
     * @param categoryId 单位所属分类
     * @param symbol 单位符号
     * @param defaultScale 单位默认精度
     * @param referenceUnit 单位是否为分类基准
     * @param refNum 对基准的比例分子
     * @param refDen 对基准的比例分母 */
    public record CatalogSnapshot(String id, String code, String name, int revision, UomStatus status,
                                  String categoryId, String symbol, Short defaultScale,
                                  Boolean referenceUnit, String refNum, String refDen) {

        public static CatalogSnapshot from(UomCategoryResponse category) {
            return new CatalogSnapshot(category.id(), category.code(), category.name(), category.revision(),
                    category.status(), null, null, null, null, null, null);
        }

        public static CatalogSnapshot from(UomModels.View unit) {
            return new CatalogSnapshot(unit.id(), unit.code(), unit.name(), unit.revision(), unit.status(),
                    unit.categoryId(), unit.symbol(), unit.defaultScale(), unit.referenceUnit(), unit.refNum(), unit.refDen());
        }
    }

    /** @param eventId 领域事件 ID
     * @param objectType 目录对象类型
     * @param objectId 对象 ID
     * @param actorId 操作者 ID
     * @param occurredAt 事件发生时间
     * @param action 操作
     * @param reason 成功操作的业务原因
     * @param before 变更前的目录字段
     * @param after 变更后的目录字段
     * @param result 业务结果
     * @param requestId 命令请求标识
     * @param correlationId 问题编号 */
    public record HistoryEntry(String eventId, UomObjectType objectType, String objectId, String actorId,
                               OffsetDateTime occurredAt, UomAction action, String reason, CatalogSnapshot before,
                               CatalogSnapshot after, String result, UUID requestId, UUID correlationId) {}
}
