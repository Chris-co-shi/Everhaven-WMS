package com.everhaven.wms.masterdata.service;

import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.masterdata.dto.UomOperations.Dependencies;
import com.everhaven.wms.masterdata.entity.UomStatus;
import com.everhaven.wms.masterdata.error.MasterdataErrorCode;
import com.everhaven.wms.masterdata.model.UomAction;

import java.util.List;

import static com.everhaven.wms.masterdata.entity.UomStatus.DISABLED;
import static com.everhaven.wms.masterdata.entity.UomStatus.ENABLED;
import static com.everhaven.wms.masterdata.entity.UomStatus.VOID;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_DEPENDENCY;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_INVALID;

/** 管理分类与单位共有的生命周期转换规则。 */
final class UomLifecycle {
    private UomLifecycle() {}

    static MasterdataErrorCode statusBlocker(UomStatus status, UomAction action) {
        return switch (action) {
            case ENABLE -> status == DISABLED ? null : MD_DEPENDENCY;
            case DISABLE -> status == ENABLED ? null : MD_DEPENDENCY;
            case VOID, DELETE -> status == VOID ? MD_DEPENDENCY : null;
            case SAVE -> throw new WmsException(MD_UNIT_INVALID);
        };
    }

    static UomStatus next(UomAction action) {
        return switch (action) {
            case ENABLE -> ENABLED;
            case DISABLE -> DISABLED;
            case VOID -> VOID;
            case DELETE, SAVE -> throw new WmsException(MD_UNIT_INVALID);
        };
    }

    static Dependencies preview(int revision, MasterdataErrorCode blocker, String warning) {
        return new Dependencies(revision, blocker == null, blocker == null ? List.of() : List.of(blocker.code()),
                warning == null ? List.of() : List.of(warning));
    }
}
