package com.everhaven.wms.masterdata.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.masterdata.dto.UomCategoryPageParams;
import com.everhaven.wms.masterdata.dto.UomCategoryResponse;
import com.everhaven.wms.masterdata.dto.UomCategorySaveRequest;
import com.everhaven.wms.masterdata.dto.UomOperations.CatalogSnapshot;
import com.everhaven.wms.masterdata.dto.UomOperations.Command;
import com.everhaven.wms.masterdata.dto.UomOperations.Dependencies;
import com.everhaven.wms.masterdata.dto.UomOperations.Receipt;
import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import com.everhaven.wms.masterdata.entity.UomStatus;
import com.everhaven.wms.masterdata.error.MasterdataErrorCode;
import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.repository.UomRepository;
import com.everhaven.wms.masterdata.repository.UomCategoryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Objects;
import java.util.UUID;

import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_DEPENDENCY;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_USAGE_LOCKED;
import static com.everhaven.wms.masterdata.model.UomObjectType.CATEGORY;

import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_CODE_EXISTS;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_INVALID;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_NOT_FOUND;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_STALE;

/**
 * 实现计量单位分类的应用用例。
 * 负责分类输入校验、分类编码唯一性检查、更新时的版本比较，以及新增、更新和删除的事务边界。
 */
@Service
public class UomCategoryService {

    private final UomCategoryRepository repository;

    private final UomRepository units;
    private final UomJournal journal;

    public UomCategoryService(UomCategoryRepository repository, UomRepository units, UomJournal journal) {
        this.repository = repository;
        this.units = units;
        this.journal = journal;
    }

    @Transactional(readOnly = true)
    public UomCategoryResponse get(Long id) {
        return UomCategoryResponse.from(requireCategory(id));
    }

    /**
     * 按白名单字段筛选和排序，追加分类 ID 作为稳定排序条件。
     *
     * @param query Core 分页请求，页码从 1 开始，每页最多 100 条
     * @return 映射后的分页响应数据
     */
    @Transactional(readOnly = true)
    public PageResult<UomCategoryResponse> list(PageQuery<UomCategoryPageParams> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        // Spring Data 的页索引从 0 开始，接口页码从 1 开始。
        var params = query.params();
        var sort = Sort.by("id");
        if (params != null && params.sortBy() != null) {
            String property = switch (params.sortBy()) {
                case CODE -> "code";
                case NAME -> "name";
                case REVISION -> "revision";
            };
            var direction = Boolean.TRUE.equals(params.descending()) ? Sort.Direction.DESC : Sort.Direction.ASC;
            sort = Sort.by(direction, property).and(sort);
        }
        var pageable = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(), sort);
        String keyword = params == null || params.keyword() == null ? "" : params.keyword().strip();
        var categories = repository.search(keyword, params == null ? null : params.status(), pageable);
        var page = categories.map(UomCategoryResponse::from);
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /** 保存分类时保留旧行的原始编码和历史使用保护。 */
    public UomCategoryResponse save(UomCategorySaveRequest request, String actor, UUID requestId) {
        return journal.execute(actor, CATEGORY, UomAction.SAVE, request.id(), requestId, request,
                null, UomCategoryResponse.class, () -> saveChange(request));
    }

    private UomJournal.Change<UomCategoryResponse> saveChange(UomCategorySaveRequest request) {
        validate(request);
        CatalogSnapshot before = null;
        UomCategoryEntity category;
        if (request.id() == null) {
            category = new UomCategoryEntity(request.code(), request.name());
        } else {
            category = lockCategory(request.id());
            requireVersion(category, request.revision());
            if (category.getStatus() == UomStatus.VOID) throw new WmsException(MD_DEPENDENCY);
            if (!category.getCode().equals(request.code())) {
                if (category.isUsageUnverified()) throw new WmsFieldException(MD_USAGE_LOCKED, "code");
                if (units.countByCategoryId(category.getId()) > 0) throw new WmsFieldException(MD_DEPENDENCY, "code");
            }
            before = CatalogSnapshot.from(UomCategoryResponse.from(category));
        }
        requireAvailableCode(request.code(), category.getId());
        category.update(request.code(), request.name());
        var view = UomCategoryResponse.from(repository.saveAndFlush(category));
        return new UomJournal.Change<>(category.getId(), before, CatalogSnapshot.from(view), event -> view);
    }

    @Transactional(readOnly = true)
    public Dependencies dependencies(long id, UomAction action) {
        var category = requireCategory(id);
        String warning = action == UomAction.DISABLE && units.countByCategoryIdAndStatusNot(id, UomStatus.VOID) > 0
                ? "masterdata.uom.category_disable_warning" : null;
        return UomLifecycle.preview(category.getRevision(), blocker(category, action), warning);
    }

    /** 分类状态只修改分类行，提交时重查依赖。 */
    public Receipt act(long id, UomAction action, Command command, String actor) {
        return journal.execute(actor, CATEGORY, action, id, command.requestId(), command, command.reason(),
                Receipt.class, () -> {
                    command.validate();
                    var category = lockCategory(id);
                    requireVersion(category, command.revision());
                    var blocked = blocker(category, action);
                    if (blocked != null) throw new WmsException(blocked);
                    var before = UomCategoryResponse.from(category);
                    if (action == UomAction.DELETE) {
                        repository.delete(category);
                        repository.flush();
                        return new UomJournal.Change<>(id, CatalogSnapshot.from(before), null,
                                event -> new Receipt(before.id(), null, true, event));
                    }
                    category.changeStatus(UomLifecycle.next(action));
                    repository.flush();
                    var after = UomCategoryResponse.from(category);
                    return new UomJournal.Change<>(id, CatalogSnapshot.from(before), CatalogSnapshot.from(after),
                            event -> new Receipt(after.id(), after.status(), false, event));
                });
    }

    private MasterdataErrorCode blocker(UomCategoryEntity category, UomAction action) {
        var statusBlock = UomLifecycle.statusBlocker(category.getStatus(), action);
        if (statusBlock != null) return statusBlock;
        if (category.isUsageUnverified() && (action == UomAction.DELETE || action == UomAction.VOID)) return MD_USAGE_LOCKED;
        if (action == UomAction.DELETE) {
            if (units.countByCategoryId(category.getId()) > 0) return MD_DEPENDENCY;
        }
        if (action == UomAction.VOID && units.countByCategoryIdAndStatusNot(category.getId(), UomStatus.VOID) > 0) {
            return MD_DEPENDENCY;
        }
        return null;
    }

    private static void requireVersion(UomCategoryEntity category, Integer revision) {
        if (!Objects.equals(category.getRevision(), revision)) throw new WmsException(UOM_CATEGORY_STALE);
    }

    private UomCategoryEntity lockCategory(Long id) {
        return repository.lockById(id).orElseThrow(() -> new WmsException(UOM_CATEGORY_NOT_FOUND));
    }

    private UomCategoryEntity requireCategory(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new WmsException(UOM_CATEGORY_NOT_FOUND));
    }

    private void requireAvailableCode(String code, Long categoryId) {
        repository.findByBusinessCode(code)
                .filter(existing -> !Objects.equals(existing.getId(), categoryId))
                .ifPresent(existing -> {
                    throw new WmsFieldException(UOM_CATEGORY_CODE_EXISTS, "code");
                });
    }

    private static void validate(UomCategorySaveRequest request) {
        validateText(request.code(), "code");
        validateText(request.name(), "name");
        if (request.id() != null && (request.id() <= 0 || request.revision() == null || request.revision() < 0)) {
            throw new WmsException(UOM_CATEGORY_INVALID);
        }
    }

    private static void validateText(String value, String field) {
        if (!StringUtils.hasText(value) || value.codePointCount(0, value.length()) > 255) {
            throw new WmsFieldException(UOM_CATEGORY_INVALID, field);
        }
    }
}
