package com.everhaven.wms.masterdata.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** 绑定单位默认精度，拒绝将小数或字符串隐式转换为整数。 */
public class UnitScaleDeserializer extends ValueDeserializer<Short> {

    @Override
    public Short deserialize(JsonParser parser, DeserializationContext context) {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return (Short) context.handleUnexpectedToken(Short.class, parser);
        }
        return parser.getShortValue();
    }
}
