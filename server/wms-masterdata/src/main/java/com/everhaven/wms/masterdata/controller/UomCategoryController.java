package com.everhaven.wms.masterdata.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.wms.masterdata.dto.UomCategoryPageParams;
import com.everhaven.wms.masterdata.dto.UomCategoryResponse;
import com.everhaven.wms.masterdata.dto.UomCategorySaveRequest;
import com.everhaven.wms.masterdata.service.UomCategoryService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import com.everhaven.wms.masterdata.dto.UomOperations.Command;
import com.everhaven.wms.masterdata.dto.UomOperations.Dependencies;
import com.everhaven.wms.masterdata.dto.UomOperations.Receipt;
import com.everhaven.wms.masterdata.dto.UomOperations.CommandResult;
import com.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry;
import com.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter;
import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.service.UomJournal;

import java.security.Principal;
import java.util.UUID;

import static com.everhaven.wms.masterdata.model.UomObjectType.CATEGORY;

/**
 * 提供计量单位分类的新增、修改、查询、分页和删除接口。
 * 负责 HTTP 参数绑定与成功响应组装，分类规则、分页和版本校验由 {@link UomCategoryService} 执行。
 *
 * @author 史偕成
 * @date 2026/12/05 15:20
 */
@RestController
@RequestMapping("/uom-category")
public class UomCategoryController {

    private final UomCategoryService service;
    private final UomJournal journal;

    public UomCategoryController(UomCategoryService service, UomJournal journal) {
        this.service = service;
        this.journal = journal;
    }

    @PostMapping("/save")
    public Result<UomCategoryResponse> save(@RequestBody UomCategorySaveRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID requestId, Principal principal) {
        return Result.success(service.save(request, principal.getName(), requestId));
    }

    @GetMapping("/{id}")
    public Result<UomCategoryResponse> get(@PathVariable("id") Long id) {
        return Result.success(service.get(id));
    }

    /**
     * 从 JSON 请求体绑定 Core 分页请求并查询分类。
     *
     * @param query 分页请求，`params` 可传空对象，筛选及排序由后端执行
     * @return 分类记录及分页信息
     */
    @PostMapping("/page")
    public Result<PageResult<UomCategoryResponse>> list(
            @RequestBody PageQuery<UomCategoryPageParams> query) {
        return Result.success(service.list(query));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id,
            @RequestParam(name = "expectedRevision", required = false) Integer expectedRevision,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID requestId,
            @RequestHeader(name = "X-Uom-Reason", required = false) String reason, Principal principal) {
        service.act(id, UomAction.DELETE, new Command(expectedRevision, reason, requestId), principal.getName());
        return Result.success();
    }

    @GetMapping("/{id}/dependencies")
    public Result<Dependencies> categoryDependencies(@PathVariable("id") long id,
            @RequestParam("action") String action) {
        return Result.success(service.dependencies(id, UomAction.lifecycle(action)));
    }

    @PostMapping("/{id}/actions/{action}")
    public Result<Receipt> actOnCategory(@PathVariable("id") long id, @PathVariable("action") String action,
            @RequestBody Command request, Principal principal) {
        return Result.success(service.act(id, UomAction.lifecycle(action), request, principal.getName()));
    }

    @PostMapping("/{id}/history/page")
    public Result<PageResult<HistoryEntry>> categoryHistory(@PathVariable("id") long id,
            @RequestBody PageQuery<HistoryFilter> query) {
        return Result.success(journal.history(CATEGORY, id, query));
    }

    @GetMapping("/commands/{requestId}")
    public Result<CommandResult> categoryReceipt(@PathVariable("requestId") UUID requestId,
            @RequestParam("operation") String operation, Principal principal) {
        var action = "save".equals(operation) ? UomAction.SAVE : UomAction.lifecycle(operation);
        return Result.success(journal.receipt(principal.getName(), CATEGORY, action, requestId));
    }
}
