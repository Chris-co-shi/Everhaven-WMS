package com.everhaven.wms.system.auth.service;

import lombok.RequiredArgsConstructor;
import com.everhaven.wms.system.auth.repository.AuthSessionCleanupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * 分批清理已经过保留宽限的会话、关联的刷新凭据及过期限流状态。
 */
@Service
@RequiredArgsConstructor
public class AuthSessionCleanup {

    private final AuthSessionCleanupRepository repository;

    @Transactional
    public void cleanup(OffsetDateTime sessionCutoff, int batchSize) {
        repository.deleteExpiredSessionsAndCredentials(sessionCutoff, batchSize);
        repository.deleteExpiredLoginLimits(batchSize);
    }
}
