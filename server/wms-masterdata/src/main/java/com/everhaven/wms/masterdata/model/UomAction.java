package com.everhaven.wms.masterdata.model;

import com.everhaven.wms.common.error.WmsException;

import java.util.Locale;

import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_INVALID;

/** 计量目录中的保存和生命周期动作。 */
public enum UomAction {
    SAVE, ENABLE, DISABLE, VOID, DELETE;

    public static UomAction lifecycle(String value) {
        for (var action : values()) {
            if (action != SAVE && action.name().toLowerCase(Locale.ROOT).equals(value)) return action;
        }
        throw new WmsException(MD_UNIT_INVALID);
    }
}
