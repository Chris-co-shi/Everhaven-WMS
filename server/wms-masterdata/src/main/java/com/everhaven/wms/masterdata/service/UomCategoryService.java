package com.everhaven.wms.masterdata.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.masterdata.dto.UomCategoryPageParams;
import com.everhaven.wms.masterdata.dto.UomCategoryResponse;
import com.everhaven.wms.masterdata.dto.UomCategorySaveRequest;
import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import com.everhaven.wms.masterdata.repository.UomCategoryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Objects;

import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_CODE_EXISTS;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_INVALID;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_NOT_FOUND;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_STALE;

/**
 * 实现计量单位分类的应用用例。
 * 负责分类输入校验、分类编码唯一性检查、更新时的版本比较，以及新增、更新和删除的事务边界。
 */
@Service
@Transactional(readOnly = true)
public class UomCategoryService {

    private final UomCategoryRepository repository;

    public UomCategoryService(UomCategoryRepository repository) {
        this.repository = repository;
    }

    public UomCategoryResponse get(Long id) {
        return UomCategoryResponse.from(requireCategory(id));
    }

    /**
     * 按白名单字段筛选和排序，追加分类 ID 作为稳定排序条件。
     *
     * @param query Core 分页请求，页码从 1 开始，每页最多 100 条
     * @return 映射后的分页响应数据
     */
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
        var categories = keyword.isEmpty() ? repository.findAll(pageable)
                : repository.findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase(keyword, keyword, pageable);
        var page = categories.map(UomCategoryResponse::from);
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /**
     * 根据请求的 ID 新建或更新分类。
     * 更新时校验现有记录版本，保存前检查分类编码是否已被占用。
     *
     * @param request 分类字段及编辑版本
     * @return 保存后的分类展示数据
     */
    @Transactional
    public UomCategoryResponse save(UomCategorySaveRequest request) {
        validate(request);
        if (request.id() == null) {
            requireAvailableCode(request.code(), null);
            UomCategoryEntity category = new UomCategoryEntity(request.code(), request.name());
            return UomCategoryResponse.from(repository.save(category));
        }

        UomCategoryEntity category = requireCategory(request.id());
        if (!Objects.equals(category.getRevision(), request.revision())) {
            throw new WmsException(UOM_CATEGORY_STALE);
        }
        requireAvailableCode(request.code(), category.getId());
        category.update(request.code(), request.name());
        // 响应包含本次写入产生的 JPA 版本。
        repository.flush();
        return UomCategoryResponse.from(category);
    }

    /**
     * 从计量单位分类目录删除指定记录。
     *
     * @param id 分类记录 ID
     * @param expectedRevision 前端读取的版本，旧调用方可以省略
     */
    @Transactional
    public void delete(Long id, Integer expectedRevision) {
        var category = requireCategory(id);
        if (expectedRevision != null && !Objects.equals(category.getRevision(), expectedRevision)) {
            throw new WmsException(UOM_CATEGORY_STALE);
        }
        repository.delete(category);
    }

    private UomCategoryEntity requireCategory(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new WmsException(UOM_CATEGORY_NOT_FOUND));
    }

    private void requireAvailableCode(String code, Long categoryId) {
        repository.findByCode(code)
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
