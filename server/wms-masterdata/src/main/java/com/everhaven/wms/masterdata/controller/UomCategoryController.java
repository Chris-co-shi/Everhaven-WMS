package com.everhaven.wms.masterdata.controller;

import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.wms.masterdata.dto.UomCategoryResponse;
import com.everhaven.wms.masterdata.dto.UomCategorySaveRequest;
import com.everhaven.wms.masterdata.service.UomCategoryService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

/**
 * @author 史偕成
 * @date 2026/12/05 15:20
 **/
@RestController
@RequestMapping("/uom-category")
public class UomCategoryController {

    private final UomCategoryService service;

    public UomCategoryController(UomCategoryService service) {
        this.service = service;
    }

    @PostMapping("/save")
    public Result<UomCategoryResponse> save(@RequestBody UomCategorySaveRequest request) {
        return Result.success(service.save(request));
    }

    @GetMapping("/{id}")
    public Result<UomCategoryResponse> get(@PathVariable("id") Long id) {
        return Result.success(service.get(id));
    }

    @GetMapping
    public Result<PageResult<UomCategoryResponse>> list(
            @RequestParam(name = "pageNo", defaultValue = "1") int pageNo,
            @RequestParam(name = "pageSize", defaultValue = "20") int pageSize) {
        if (pageNo < 1 || pageSize < 1 || pageSize > 100) {
            throw new UomCategoryService.Rejected(UomCategoryService.Reason.INVALID,
                    "页码从 1 开始，每页记录数为 1 至 100");
        }
        Page<UomCategoryResponse> page = service.list(PageRequest.of(pageNo - 1, pageSize, Sort.by("id")));
        return Result.success(new PageResult<>(page.getContent(), pageNo, pageSize,
                page.getTotalElements(), page.getTotalPages()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return Result.success();
    }

    @ExceptionHandler(UomCategoryService.Rejected.class)
    ResponseEntity<Result<Void>> handleRejected(UomCategoryService.Rejected exception) {
        String message = exception.getMessage();
        return switch (exception.reason()) {
            case INVALID -> error(HttpStatus.BAD_REQUEST, "UOM_CATEGORY_INVALID", message);
            case NOT_FOUND -> error(HttpStatus.NOT_FOUND, "UOM_CATEGORY_NOT_FOUND", message);
            case DUPLICATE -> error(HttpStatus.CONFLICT, "UOM_CATEGORY_CODE_EXISTS", message);
            case STALE -> error(HttpStatus.CONFLICT, "UOM_CATEGORY_STALE", message);
        };
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<Result<Void>> handleConcurrentChange() {
        return error(HttpStatus.CONFLICT, "UOM_CATEGORY_STALE", "分类已被修改或删除，请刷新后重试");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Result<Void>> handleIntegrityViolation(DataIntegrityViolationException exception) {
        if (!(exception.getMostSpecificCause() instanceof SQLException sql) || sql.getSQLState() == null) {
            throw exception;
        }
        return switch (sql.getSQLState()) {
            case "23505" -> error(HttpStatus.CONFLICT, "UOM_CATEGORY_KEY_CONFLICT", "分类编码或主键已存在");
            case "23503", "23001" -> error(HttpStatus.CONFLICT, "UOM_CATEGORY_IN_USE", "分类仍被引用，无法删除");
            case "22001" -> error(HttpStatus.BAD_REQUEST, "UOM_CATEGORY_INVALID", "分类编码或名称超出长度限制");
            default -> throw exception;
        };
    }

    private static ResponseEntity<Result<Void>> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(Result.failure(code, message));
    }
}
