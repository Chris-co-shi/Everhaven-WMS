package com.everhaven.wms.system.enterprise;

import com.everhaven.core.error.ErrorCode;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/** 维护企业的对外显示档案，并将实际版本变更与审计原子提交。 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnterpriseProfileService {
    private static final String BRAND = "EverHaven WMS";

    private final EnterpriseProfileRepository profiles;
    private final AuthSecurityAuditService audit;

    /**
     * @param version 当前记录版本
     * @param name 企业名称，尚未配置时为空
     * @param shortName 可选企业简称
     * @param displayName 实际显示名称，未配置时为产品品牌
     */
    public record View(String version, String name, String shortName, String displayName) {}

    /**
     * @param version 客户端读取的档案版本
     * @param name 必填企业名称
     * @param shortName 可选企业简称
     */
    public record Change(String version, String name, String shortName) {}

    public View get() {
        return view(singleton());
    }

    @Transactional
    public View update(Change change, String actor) {
        var profile = singleton();
        if (!Long.toString(profile.getVersion()).equals(change.version())) {
            throw new WmsException(Failure.CONFLICT);
        }
        String name = checked("name", change.name(), 160, true);
        String shortName = checked("shortName", change.shortName(), 80, false);
        var before = view(profile);
        if (profile.update(name, shortName)) {
            profiles.flush();
            audit.recordManagementSuccess("ENTERPRISE_PROFILE_UPDATED", "ENTERPRISE", EnterpriseProfile.ID, actor,
                    OffsetDateTime.now(ZoneOffset.UTC), Map.of("before", before, "after", view(profile)));
        }
        return view(profile);
    }

    private EnterpriseProfile singleton() {
        return profiles.findById(EnterpriseProfile.ID).orElseThrow();
    }

    private static View view(EnterpriseProfile profile) {
        return new View(Long.toString(profile.getVersion()), profile.getName(), profile.getShortName(),
                profile.getName() == null ? BRAND : profile.getName());
    }

    private static String checked(String field, String input, int limit, boolean required) {
        if (input == null || input.isBlank()) {
            if (required) throw new WmsFieldException(Failure.INVALID, field);
            return null;
        }
        String value = input.strip();
        if (value.length() > limit) throw new WmsFieldException(Failure.INVALID, field);
        return value;
    }

    /** 企业档案写入可返回的业务错误。 */
    @Getter
    @Accessors(fluent = true)
    @RequiredArgsConstructor
    enum Failure implements ErrorCode {
        CONFLICT("DATA_VERSION_CONFLICT", "common.versionconflict", "企业档案已更新，请重新读取"),
        INVALID("ENTERPRISE_PROFILE_INVALID", "system.enterprise.invalid", "企业档案字段不合法");

        private final String code;
        private final String messageKey;
        private final String defaultMessage;
    }
}
