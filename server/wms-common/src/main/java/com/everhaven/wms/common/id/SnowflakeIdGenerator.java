
package com.everhaven.wms.common.id;

import cn.hutool.core.lang.Snowflake;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import org.hibernate.generator.EventTypeSets;

import java.util.EnumSet;

/**
 * 将 WMS 的雪花 ID 生成器接入 Hibernate 的插入生命周期。
 * 被 {@link SnowflakeId} 标记的实体字段在数据库写入前获得 ID。
 *
 * @author 史偕成
 * @date 2026/12/05 09:31
 */
public class SnowflakeIdGenerator implements BeforeExecutionGenerator {

    private final Snowflake snowflake;

    public SnowflakeIdGenerator(Snowflake snowflake) {
        this.snowflake = snowflake;
    }

    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner, Object currentValue, EventType eventType) {
        return snowflake.nextId();
    }

    @Override
    public EnumSet<EventType> getEventTypes() {
        return EventTypeSets.INSERT_ONLY;
    }
}
