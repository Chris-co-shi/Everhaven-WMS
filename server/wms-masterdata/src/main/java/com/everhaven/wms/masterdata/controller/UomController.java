package com.everhaven.wms.masterdata.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.wms.masterdata.dto.UomModels;
import com.everhaven.wms.masterdata.service.UomService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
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

import static com.everhaven.wms.masterdata.model.UomObjectType.UNIT;

/** 计量单位目录维护和只读精确预览的 HTTP 边界。 */
@RestController
@RequestMapping("/masterdata/units")
public class UomController {
    private final UomService service;
    private final UomJournal journal;

    public UomController(UomService service, UomJournal journal) {
        this.service = service;
        this.journal = journal;
    }

    @GetMapping("/{id}")
    public Result<UomModels.View> unit(@PathVariable("id") long id) {
        return Result.success(service.get(id));
    }

    @PostMapping("/page")
    public Result<PageResult<UomModels.View>> units(@RequestBody PageQuery<UomModels.Search> query) {
        return Result.success(service.list(query));
    }

    @PostMapping("/save")
    public Result<UomModels.View> saveUnit(@RequestBody UomModels.Save request,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID requestId, Principal principal) {
        return Result.success(service.save(request, principal.getName(), requestId));
    }

    @PostMapping("/preview-conversion")
    public Result<UomModels.Conversion> previewConversion(@RequestBody UomModels.Convert request) {
        return Result.success(service.preview(request));
    }

    @PostMapping("/preview-quantity")
    public Result<UomModels.QuantityCheck> previewQuantity(@RequestBody UomModels.CheckQuantity request) {
        return Result.success(service.checkQuantity(request));
    }

    @GetMapping("/{id}/dependencies")
    public Result<Dependencies> unitDependencies(@PathVariable("id") long id,
            @RequestParam("action") String action) {
        return Result.success(service.dependencies(id, UomAction.lifecycle(action)));
    }

    @PostMapping("/{id}/actions/{action}")
    public Result<Receipt> actOnUnit(@PathVariable("id") long id, @PathVariable("action") String action,
            @RequestBody Command request, Principal principal) {
        return Result.success(service.act(id, UomAction.lifecycle(action), request, principal.getName()));
    }

    @PostMapping("/{id}/history/page")
    public Result<PageResult<HistoryEntry>> unitHistory(@PathVariable("id") long id,
            @RequestBody PageQuery<HistoryFilter> query) {
        return Result.success(journal.history(UNIT, id, query));
    }

    @GetMapping("/commands/{requestId}")
    public Result<CommandResult> unitReceipt(@PathVariable("requestId") UUID requestId,
            @RequestParam("operation") String operation, Principal principal) {
        var action = "save".equals(operation) ? UomAction.SAVE : UomAction.lifecycle(operation);
        return Result.success(journal.receipt(principal.getName(), UNIT, action, requestId));
    }
}
