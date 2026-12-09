package com.everhaven.wms.i18n;

import cn.hutool.core.lang.Snowflake;
import com.everhaven.i18n.store.I18nManagementQueryStore;
import com.everhaven.i18n.store.I18nManagementStore;
import com.everhaven.i18n.store.I18nReadStore;
import com.everhaven.i18n.transaction.I18nUnitOfWork;
import com.everhaven.i18n.transaction.I18nWriteContext;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.i18n.repository.I18nTranslationRepository;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Objects;
import java.util.function.Function;

/**
 * 将 Framework 的国际化工作单元接入 WMS 的 Spring 事务。
 * 运行时和管理读取使用只读一致性快照，管理写入在同一事务内比较版本并保存整个聚合。
 * 变更通知在最外层事务提交成功后执行，Store 的使用范围限定在对应回调。
 */
@Component
@Slf4j
final class SpringI18nUnitOfWork implements I18nUnitOfWork {
    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final I18nMessageRepository messages;
    private final I18nTranslationRepository translations;
    private final LocaleRepository locales;
    private final Snowflake ids;
    private final TransactionTemplate readTransaction;
    private final TransactionTemplate writeTransaction;

    SpringI18nUnitOfWork(DataSource dataSource, I18nMessageRepository messages,
                        I18nTranslationRepository translations, LocaleRepository locales, Snowflake ids,
                        PlatformTransactionManager transactionManager) {
        this.dataSource = dataSource;
        this.jdbc = new JdbcTemplate(dataSource);
        this.messages = messages;
        this.translations = translations;
        this.locales = locales;
        this.ids = ids;
        this.readTransaction = new TransactionTemplate(transactionManager);
        this.readTransaction.setReadOnly(true);
        this.readTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.writeTransaction = new TransactionTemplate(transactionManager);
        this.writeTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /**
     * 在只读一致性快照中访问运行时 Store。
     */
    @Override
    public <T> T readRuntime(Function<I18nReadStore, T> action) {
        validateExistingTransaction(true);
        return readTransaction.execute(status -> {
            var store = new JpaI18nReadStore(messages);
            try {
                return action.apply(store);
            } finally {
                store.close();
            }
        });
    }

    /**
     * 在只读一致性快照中访问管理查询 Store。
     */
    @Override
    public <T> T readManagement(Function<I18nManagementQueryStore, T> action) {
        validateExistingTransaction(true);
        return readTransaction.execute(status -> withManagementStore(false, action::apply));
    }

    /**
     * 在同一事务内执行管理保存和通知注册。
     * 外层事务存在且兼容时，回调的返回值由外层事务决定最终是否提交。
     */
    @Override
    public <T> T writeManagement(Function<I18nWriteContext, T> action) {
        validateExistingTransaction(false);
        return writeTransaction.execute(status -> withManagementStore(true, store -> action.apply(new I18nWriteContext() {
            @Override
            public I18nManagementStore store() {
                store.requireWritable();
                return store;
            }

            @Override
            public void afterCommit(Runnable action) {
                store.requireWritable();
                Objects.requireNonNull(action, "提交后任务不能为空");
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            action.run();
                        } catch (RuntimeException | Error exception) {
                            log.error("WMS 国际化变更已提交，提交后任务执行失败", exception);
                        }
                    }
                });
            }
        })));
    }

    private <T> T withManagementStore(boolean writable, Function<JpaI18nManagementStore, T> action) {
        var store = new JpaI18nManagementStore(messages, translations, locales, ids, writable);
        try {
            return action.apply(store);
        } finally {
            store.close();
        }
    }

    private void validateExistingTransaction(boolean readOnly) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            return;
        }
        if (!TransactionSynchronizationManager.hasResource(dataSource)
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly() != readOnly) {
            throw new IllegalTransactionStateException("WMS 国际化工作单元与外层事务的数据源或只读属性不兼容");
        }

        Integer isolation = TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();
        if (isolation == null) {
            isolation = jdbc.execute((ConnectionCallback<Integer>) Connection::getTransactionIsolation);
        }
        boolean repeatableSnapshot = Integer.valueOf(TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(isolation)
                || Integer.valueOf(TransactionDefinition.ISOLATION_SERIALIZABLE).equals(isolation);
        boolean readCommitted = Integer.valueOf(TransactionDefinition.ISOLATION_READ_COMMITTED).equals(isolation);
        if (readOnly ? !repeatableSnapshot : !readCommitted) {
            throw new IllegalTransactionStateException("WMS 国际化读取需要一致性快照，管理写入需要 READ COMMITTED");
        }
    }
}
