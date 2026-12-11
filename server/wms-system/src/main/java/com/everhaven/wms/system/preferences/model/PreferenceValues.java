package com.everhaven.wms.system.preferences.model;

/**
 * 持久化偏好的业务值，不包含 HTTP 修改请求或编辑版本；空字段表示继承。
 *
 * @param locale 语言标签
 * @param timeZone IANA 时区
 * @param dateFormat 日期显示样式
 * @param timeFormat 小时制
 * @param numberFormat 数字分组样式
 * @param theme 主题
 * @param density 显示密度
 * @param defaultPageSize 默认每页行数
 */
public record PreferenceValues(String locale, String timeZone, String dateFormat, String timeFormat,
                               String numberFormat, String theme, String density, Integer defaultPageSize) {}
