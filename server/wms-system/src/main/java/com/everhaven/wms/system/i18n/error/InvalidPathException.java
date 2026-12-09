package com.everhaven.wms.system.i18n.error;

/**
 * 标识 I18n HTTP 路径中的消息键或语言标签格式无效。
 * 保留底层参数校验异常供诊断，由启动模块的统一 Advice 转换为 HTTP 400。
 *
 * @author 史偕成
 * @date 2026/12/07 12:36
 */
public class InvalidPathException extends RuntimeException{

    public InvalidPathException(IllegalArgumentException cause) {
        super(cause);
    }
}
