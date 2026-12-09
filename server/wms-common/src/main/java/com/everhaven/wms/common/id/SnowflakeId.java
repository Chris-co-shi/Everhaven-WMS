package com.everhaven.wms.common.id;

import org.hibernate.annotations.IdGeneratorType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记由 Hibernate 在插入时生成雪花 ID 的实体字段。
 * 生成逻辑通过 {@link SnowflakeIdGenerator} 复用 WMS 共用的 ID 生成组件。
 *
 * @author 史偕成
 * @date 2026/12/05 09:28
 */
@IdGeneratorType(SnowflakeIdGenerator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface SnowflakeId {
}
