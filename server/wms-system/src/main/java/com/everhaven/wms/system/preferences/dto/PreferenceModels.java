package com.everhaven.wms.system.preferences.dto;

import java.util.List;

/** 偏好接口的配置、版本及可选项契约。 */
public final class PreferenceModels {
    private PreferenceModels() {}

    /**
     * 配置值。个人或系统覆盖值允许为空，生效视图包含全部配置。
     *
     * @param locale 语言标签
     * @param timeZone IANA 时区
     * @param dateFormat 日期展示样式
     * @param timeFormat 小时制
     * @param numberFormat 数字分组样式
     * @param theme 主题
     * @param density 显示密度
     * @param defaultPageSize 默认每页行数
     */
    public record Values(String locale,
                         String timeZone,
                         String dateFormat,
                         String timeFormat,
                         String numberFormat,
                         String theme,
                         String density,
                         Integer defaultPageSize) {}

    /**
     * 偏好快照。
     *
     * @param version 字符串版本，尚无记录时为空
     * @param overrides 当前保存的覆盖项
     * @param effective 合并后的实际配置
     */
    public record View(String version, Values overrides, Values effective) {}

    /**
     * 修改偏好的一组操作。
     *
     * @param expectedVersion 读取的版本，首次创建个人覆盖时为空
     * @param values 要设置的非空字段，其余字段保持原值
     * @param inherit 要恢复继承的字段
     */
    public record Change(String expectedVersion, Values values, List<Field> inherit) {}

    /** 支持继承的配置字段。 */
    public enum Field { locale, timeZone, dateFormat, timeFormat, numberFormat, theme, density, defaultPageSize }

    /**
     * 整体重置请求。
     *
     * @param expectedVersion 读取的版本，无个人记录时为空
     */
    public record Reset(String expectedVersion) {}

    /**
     * 供表单使用的合法配置值。
     *
     * @param locales 启用的语言标签
     * @param timeZones 可用 IANA 时区
     * @param dateFormats 日期格式枚举
     * @param timeFormats 时间格式枚举
     * @param numberFormats 数字格式枚举
     * @param themes 主题枚举
     * @param densities 密度枚举
     * @param pageSizes 可用页大小
     */
    public record Options(List<String> locales, List<String> timeZones, List<String> dateFormats,
                          List<String> timeFormats, List<String> numberFormats, List<String> themes,
                          List<String> densities, List<Integer> pageSizes) {}

    /**
     * 公开启动仅需要的系统偏好。
     *
     * @param locale 默认界面语言
     * @param theme 默认主题
     */
    public record Startup(String locale, String theme) {}
}
