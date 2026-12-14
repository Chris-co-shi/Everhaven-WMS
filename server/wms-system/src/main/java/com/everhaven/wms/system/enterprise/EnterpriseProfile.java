package com.everhaven.wms.system.enterprise;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

/** 单实例企业档案。迁移创建固定记录，空名称表示沿用产品品牌。 */
@Getter
@Entity
@Table(name = "system_enterprise_profile")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EnterpriseProfile {
    static final long ID = 2132015332905185433L;

    @Id
    private Long id;

    @Version
    private long version;

    @Column(length = 160)
    private String name;

    @Column(name = "short_name", length = 80)
    private String shortName;

    boolean update(String name, String shortName) {
        if (Objects.equals(this.name, name) && Objects.equals(this.shortName, shortName)) {
            return false;
        }
        this.name = name;
        this.shortName = shortName;
        return true;
    }
}
