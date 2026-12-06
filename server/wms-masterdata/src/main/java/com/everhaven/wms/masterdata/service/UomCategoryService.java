package com.everhaven.wms.masterdata.service;

import com.everhaven.wms.masterdata.dto.UomCategoryResponse;
import com.everhaven.wms.masterdata.dto.UomCategorySaveRequest;
import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import com.everhaven.wms.masterdata.repository.UomCategoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Objects;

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

    public Page<UomCategoryResponse> list(Pageable pageable) {
        return repository.findAll(pageable).map(UomCategoryResponse::from);
    }

    @Transactional
    public UomCategoryResponse save(UomCategorySaveRequest request) {
        validate(request);
        if (request.id() == null) {
            requireAvailableCode(request.code(), null);
            UomCategoryEntity category = new UomCategoryEntity(request.code(), request.name());
            return UomCategoryResponse.from(repository.saveAndFlush(category));
        }

        UomCategoryEntity category = requireCategory(request.id());
        if (!Objects.equals(category.getRevision(), request.revision())) {
            throw new Rejected(Reason.STALE, "分类已被修改，请刷新后重试");
        }
        requireAvailableCode(request.code(), category.getId());
        category.update(request.code(), request.name());
        repository.flush();
        return UomCategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(requireCategory(id));
        repository.flush();
    }

    private UomCategoryEntity requireCategory(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new Rejected(Reason.NOT_FOUND, "计量单位分类不存在"));
    }

    private void requireAvailableCode(String code, Long categoryId) {
        repository.findByCode(code)
                .filter(existing -> !Objects.equals(existing.getId(), categoryId))
                .ifPresent(existing -> {
                    throw new Rejected(Reason.DUPLICATE, "分类编码已存在");
                });
    }

    private static void validate(UomCategorySaveRequest request) {
        if (!StringUtils.hasText(request.code()) || !StringUtils.hasText(request.name())) {
            throw new Rejected(Reason.INVALID, "分类编码和名称不能为空");
        }
        if (request.id() != null && (request.id() <= 0 || request.revision() == null || request.revision() < 0)) {
            throw new Rejected(Reason.INVALID, "修改分类需要有效的 ID 和版本号");
        }
    }

    public enum Reason {
        INVALID, NOT_FOUND, DUPLICATE, STALE
    }

    public static class Rejected extends RuntimeException {

        private final Reason reason;

        public Rejected(Reason reason, String message) {
            super(message);
            this.reason = reason;
        }

        public Reason reason() {
            return reason;
        }
    }
}
