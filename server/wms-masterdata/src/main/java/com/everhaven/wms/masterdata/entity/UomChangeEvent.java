package com.everhaven.wms.masterdata.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.model.UomObjectType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/** 追加的计量目录领域事实及对应的成功命令回执。 */
@Getter
@Entity
@Table(name = "md_uom_change_event")
public class UomChangeEvent {
    @Id
    @SnowflakeId
    private Long id;
    @Enumerated(EnumType.STRING)
    private UomObjectType objectType;
    private Long objectId;
    private String actorId;
    private OffsetDateTime occurredAt;
    @Enumerated(EnumType.STRING)
    private UomAction action;
    private String reason;
    @JdbcTypeCode(SqlTypes.JSON)
    private String beforeData;
    @JdbcTypeCode(SqlTypes.JSON)
    private String afterData;
    private String result;
    private UUID requestId;
    private UUID correlationId;
    private String payloadHash;
    @JdbcTypeCode(SqlTypes.JSON)
    private String responseData;

    protected UomChangeEvent() {}

    public UomChangeEvent(UomObjectType objectType, Long objectId, String actorId,
                          UomAction action, String reason, String beforeData, String afterData,
                          String result, UUID requestId, UUID correlationId, String payloadHash) {
        this.objectType = objectType;
        this.objectId = objectId;
        this.actorId = actorId;
        this.action = action;
        this.reason = reason;
        this.beforeData = beforeData;
        this.afterData = afterData;
        this.result = result;
        this.requestId = requestId;
        this.correlationId = correlationId;
        this.payloadHash = payloadHash;
        this.occurredAt = OffsetDateTime.now();
    }

    public void completeReceipt(String responseData) {
        this.responseData = responseData;
    }
}
