package com.everhaven.wms.masterdata.dto;

import com.everhaven.wms.masterdata.entity.UomEntity;
import com.everhaven.wms.masterdata.entity.UomStatus;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.annotation.JsonDeserialize;

/** 计量单位的维护和换算传输模型。 */
public final class UomModels {

    private UomModels() {
    }

    /** @param keyword 编码或名称子串
     * @param categoryId 所属分类 ID
     * @param status 单位自身状态 */
    public record Search(String keyword, @JsonDeserialize(using = DecimalTextDeserializer.class) String categoryId,
                         UomStatus status) {}

    /** @param id 创建时省略的单位 ID
     * @param revision 编辑版本
     * @param categoryId 所属分类 ID
     * @param code 原始业务编码
     * @param name 显示名称
     * @param symbol 可选符号
     * @param defaultScale 默认业务小数位
     * @param referenceUnit 是否为基准
     * @param refNum 对基准的分子
     * @param refDen 对基准的分母 */
    public record Save(
            @JsonDeserialize(using = DecimalTextDeserializer.class) String id,
            Integer revision, @JsonDeserialize(using = DecimalTextDeserializer.class) String categoryId,
            String code, String name, String symbol,
            @JsonDeserialize(using = UnitScaleDeserializer.class) Short defaultScale,
            Boolean referenceUnit,
            @JsonDeserialize(using = DecimalTextDeserializer.class) String refNum,
            @JsonDeserialize(using = DecimalTextDeserializer.class) String refDen) {

        // 比例只指向分类基准。拒绝未声明的字段，避免把指定了其他基准的请求保存成另一种关系。
        @JsonAnySetter
        public void rejectUnknownField(String name, JsonNode value) {
            throw new IllegalArgumentException("单位保存请求包含未声明字段");
        }
    }

    /** @param id 单位 ID
     * @param revision 当前版本
     * @param categoryId 所属分类 ID
     * @param categoryName 所属分类名称
     * @param code 原始编码
     * @param name 显示名称
     * @param symbol 可选符号
     * @param defaultScale 默认业务小数位
     * @param referenceUnit 是否为基准
     * @param refNum 对基准的分子
     * @param refDen 对基准的分母
     * @param status 单位自身状态
     * @param categoryStatus 分类状态
     * @param eligibleForNewUse 两级均启用才具备新增引用资格 */
    public record View(String id, int revision, String categoryId, String categoryName, String code,
                       String name, String symbol, short defaultScale, boolean referenceUnit,
                       String refNum, String refDen, UomStatus status, UomStatus categoryStatus,
                       boolean eligibleForNewUse) {

        public static View from(UomEntity unit) {
            var category = unit.getCategory();
            return new View(unit.getId().toString(), unit.getRevision(), category.getId().toString(),
                    category.getName(), unit.getCode(), unit.getName(), unit.getSymbol(), unit.getDefaultScale(),
                    unit.isReferenceUnit(), asText(unit.getRefNum()), asText(unit.getRefDen()),
                    unit.getStatus(), category.getStatus(), unit.eligibleForNewUse());
        }

        private static String asText(Long value) {
            return value == null ? null : value.toString();
        }
    }

    /** @param sourceUnitId 来源单位
     * @param targetUnitId 目标单位
     * @param quantity 十进制正数量原串 */
    public record Convert(
            @JsonDeserialize(using = DecimalTextDeserializer.class) String sourceUnitId,
            @JsonDeserialize(using = DecimalTextDeserializer.class) String targetUnitId,
            @JsonDeserialize(using = DecimalTextDeserializer.class) String quantity) {}

    /** @param sourceUnitId 用于验证输入精度的单位 ID
     * @param quantity 十进制正数量原串 */
    public record CheckQuantity(
            @JsonDeserialize(using = DecimalTextDeserializer.class) String sourceUnitId,
            @JsonDeserialize(using = DecimalTextDeserializer.class) String quantity) {}

    /** @param quantity 已精确校验的原始数量
     * @param defaultScale 生效的业务精度
     * @param revision 单位版本 */
    public record QuantityCheck(String quantity, short defaultScale, int revision) {}

    /** @param sourceQuantity 来源数量原串
     * @param targetQuantity 精确换算结果
     * @param referenceUnitId 分类基准
     * @param ratioNum 来源到目标约分后的分子
     * @param ratioDen 来源到目标约分后的分母
     * @param sourceRevision 来源单位版本
     * @param targetRevision 目标单位版本
     * @param referenceRevision 基准单位版本
     * @param categoryRevision 分类版本 */
    public record Conversion(String sourceQuantity, String targetQuantity, String referenceUnitId,
                             String ratioNum, String ratioDen, int sourceRevision, int targetRevision,
                             int referenceRevision, int categoryRevision) {}
}
