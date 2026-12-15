package com.everhaven.wms.masterdata.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.masterdata.dto.UomModels;
import com.everhaven.wms.masterdata.dto.UomOperations.CatalogSnapshot;
import com.everhaven.wms.masterdata.dto.UomOperations.Command;
import com.everhaven.wms.masterdata.dto.UomOperations.Dependencies;
import com.everhaven.wms.masterdata.dto.UomOperations.Receipt;
import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import com.everhaven.wms.masterdata.entity.UomEntity;
import com.everhaven.wms.masterdata.error.MasterdataErrorCode;
import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.repository.UomCategoryRepository;
import com.everhaven.wms.masterdata.repository.UomRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

import static com.everhaven.wms.masterdata.model.UomObjectType.UNIT;

import static com.everhaven.wms.masterdata.entity.UomStatus.ENABLED;
import static com.everhaven.wms.masterdata.entity.UomStatus.VOID;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_CONVERSION_MISSING;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_DEPENDENCY;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_DIMENSION;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_INEXACT;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_QUANTITY_RANGE;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_SCALE_EXCEEDED;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_CODE_EXISTS;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_INVALID;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_NOT_FOUND;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_UNIT_STALE;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.UOM_CATEGORY_NOT_FOUND;

/** 计量单位应用服务，负责分类锁、比例约束及无写入的精确试算。 */
@Service
public class UomService {

    private static final BigDecimal LIMIT = BigDecimal.TEN.pow(18);

    private final UomRepository units;
    private final UomCategoryRepository categories;

    private final UomJournal journal;

    public UomService(UomRepository units, UomCategoryRepository categories, UomJournal journal) {
        this.units = units;
        this.categories = categories;
        this.journal = journal;
    }

    @Transactional(readOnly = true)
    public UomModels.View get(long id) {
        return UomModels.View.from(requireUnit(id));
    }

    @Transactional(readOnly = true)
    public PageResult<UomModels.View> list(PageQuery<UomModels.Search> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        var params = query.params();
        var pageable = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(), Sort.by("id"));
        String keyword = params == null || params.keyword() == null ? "" : params.keyword().strip();
        Long category = params == null || params.categoryId() == null ? null : id(params.categoryId(), "categoryId");
        var page = units.search(keyword, category, params == null ? null : params.status(), pageable)
                .map(UomModels.View::from);
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /** 按分类 ID 固定顺序加锁后重读单位版本，阻止并行指定基准和生命周期竞争。 */
    public UomModels.View save(UomModels.Save request, String actor, UUID requestId) {
        Long unitId = request.id() == null ? null : id(request.id(), "id");
        return journal.execute(actor, UNIT, UomAction.SAVE, unitId, requestId, request,
                null, UomModels.View.class, () -> saveChange(request, unitId));
    }

    private UomJournal.Change<UomModels.View> saveChange(UomModels.Save request, Long unitId) {
        text(request.code(), "code", 255);
        text(request.name(), "name", 255);
        if (request.symbol() != null) text(request.symbol(), "symbol", 32);
        if (request.defaultScale() == null || request.defaultScale() < 0 || request.defaultScale() > 12) {
            throw new WmsFieldException(MD_UNIT_INVALID, "defaultScale");
        }
        if (request.referenceUnit() == null) throw new WmsFieldException(MD_UNIT_INVALID, "referenceUnit");
        long categoryId = id(request.categoryId(), "categoryId");
        long oldCategory = unitId == null ? categoryId : units.findCategoryId(unitId)
                .orElseThrow(() -> new WmsException(MD_UNIT_NOT_FOUND));
        var first = lockCategory(Math.min(oldCategory, categoryId));
        var category = first.getId() == categoryId ? first : lockCategory(categoryId);
        if (oldCategory > categoryId) lockCategory(oldCategory);
        var unit = unitId == null ? new UomEntity(category) : requireUnit(unitId);
        if (unitId != null && (!Objects.equals(unit.getRevision(), request.revision())
                || unit.getCategory().getId() != oldCategory)) throw new WmsException(MD_UNIT_STALE);
        if (unit.getStatus() == VOID || ((unitId == null || oldCategory != categoryId)
                && category.getStatus() != ENABLED)) throw new WmsException(MD_DEPENDENCY);

        Long num = ratio(request.refNum(), "refNum");
        Long den = ratio(request.refDen(), "refDen");
        if ((num == null) != (den == null)) {
            throw new WmsFieldException(MD_UNIT_INVALID, num == null ? "refNum" : "refDen");
        }
        var base = units.findByCategoryIdAndReferenceUnitTrueAndStatusNot(categoryId, VOID);
        if (request.referenceUnit()) {
            if (num == null || num != 1 || den != 1) throw new WmsFieldException(MD_UNIT_INVALID, "refNum");
            if (base.isPresent() && !Objects.equals(base.get().getId(), unitId)) throw new WmsException(MD_DEPENDENCY);
        } else if (num != null && (base.isEmpty() || Objects.equals(base.get().getId(), unitId))) {
            throw new WmsException(MD_CONVERSION_MISSING);
        }
        if (unit.isReferenceUnit() && (!request.referenceUnit() || oldCategory != categoryId)
                && hasRatioDependents(oldCategory)) throw new WmsException(MD_DEPENDENCY);

        if (num != null) {
            long gcd = BigInteger.valueOf(num).gcd(BigInteger.valueOf(den)).longValueExact();
            num /= gcd;
            den /= gcd;
        }
        units.findByBusinessCode(request.code()).filter(existing -> !Objects.equals(existing.getId(), unitId))
                .ifPresent(existing -> { throw new WmsFieldException(MD_UNIT_CODE_EXISTS, "code"); });
        var before = unitId == null ? null : CatalogSnapshot.from(UomModels.View.from(unit));
        unit.update(category, request.code(), request.name(), request.symbol(), request.defaultScale(),
                request.referenceUnit(), num, den);
        var view = UomModels.View.from(units.saveAndFlush(unit));
        return new UomJournal.Change<>(unit.getId(), before, CatalogSnapshot.from(view), event -> view);
    }

    @Transactional(readOnly = true)
    public Dependencies dependencies(long id, UomAction action) {
        var unit = requireUnit(id);
        return UomLifecycle.preview(unit.getRevision(), blocker(unit, action), null);
    }

    /** 单位操作与新增、转入以及基准变更使用同一分类锁。 */
    public Receipt act(long id, UomAction action, Command command, String actor) {
        return journal.execute(actor, UNIT, action, id, command.requestId(), command, command.reason(),
                Receipt.class, () -> {
                    command.validate();
                    long category = units.findCategoryId(id).orElseThrow(() -> new WmsException(MD_UNIT_NOT_FOUND));
                    lockCategory(category);
                    var unit = requireUnit(id);
                    if (unit.getCategory().getId() != category || !Objects.equals(unit.getRevision(), command.revision())) {
                        throw new WmsException(MD_UNIT_STALE);
                    }
                    var blocked = blocker(unit, action);
                    if (blocked != null) throw new WmsException(blocked);
                    var before = CatalogSnapshot.from(UomModels.View.from(unit));
                    String objectId = unit.getId().toString();
                    if (action == UomAction.DELETE) {
                        units.delete(unit);
                        units.flush();
                        return new UomJournal.Change<>(id, before, null, event -> new Receipt(objectId, null, true, event));
                    }
                    unit.changeStatus(UomLifecycle.next(action));
                    units.flush();
                    return new UomJournal.Change<>(id, before, CatalogSnapshot.from(UomModels.View.from(unit)),
                            event -> new Receipt(objectId, unit.getStatus(), false, event));
                });
    }

    private MasterdataErrorCode blocker(UomEntity unit, UomAction action) {
        var statusBlock = UomLifecycle.statusBlocker(unit.getStatus(), action);
        if (statusBlock != null) return statusBlock;
        if (action == UomAction.ENABLE && unit.getCategory().getStatus() != ENABLED) return MD_DEPENDENCY;
        if ((action == UomAction.DELETE || action == UomAction.VOID) && unit.isReferenceUnit()
                && hasRatioDependents(unit.getCategory().getId())) return MD_DEPENDENCY;
        return null;
    }

    @Transactional(readOnly = true)
    public UomModels.QuantityCheck checkQuantity(UomModels.CheckQuantity request) {
        var unit = requireUnit(id(request.sourceUnitId(), "sourceUnitId"));
        if (!unit.eligibleForNewUse()) throw new WmsException(MD_DEPENDENCY);
        quantity(request.quantity(), unit.getDefaultScale());
        return new UomModels.QuantityCheck(request.quantity(), unit.getDefaultScale(), unit.getRevision());
    }

    /** 从一个 PostgreSQL 快照读取分类、单位和基准，禁止舍入。 */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public UomModels.Conversion preview(UomModels.Convert request) {
        var source = requireUnit(id(request.sourceUnitId(), "sourceUnitId"));
        var target = requireUnit(id(request.targetUnitId(), "targetUnitId"));
        long categoryId = source.getCategory().getId();
        if (categoryId != target.getCategory().getId()) throw new WmsException(MD_DIMENSION);
        if (!source.eligibleForNewUse() || !target.eligibleForNewUse()) throw new WmsException(MD_DEPENDENCY);
        var input = quantity(request.quantity(), source.getDefaultScale());
        var base = units.findByCategoryIdAndReferenceUnitTrueAndStatusNot(categoryId, VOID)
                .filter(UomEntity::eligibleForNewUse).orElseThrow(() -> new WmsException(MD_CONVERSION_MISSING));
        if (source.getRefNum() == null || target.getRefNum() == null) throw new WmsException(MD_CONVERSION_MISSING);
        var num = BigInteger.valueOf(source.getRefNum()).multiply(BigInteger.valueOf(target.getRefDen()));
        var den = BigInteger.valueOf(source.getRefDen()).multiply(BigInteger.valueOf(target.getRefNum()));
        var gcd = num.gcd(den);
        num = num.divide(gcd);
        den = den.divide(gcd);
        BigDecimal result;
        try {
            result = input.multiply(new BigDecimal(num))
                    .divide(new BigDecimal(den), target.getDefaultScale(), RoundingMode.UNNECESSARY);
        } catch (ArithmeticException inexact) {
            throw new WmsFieldException(MD_INEXACT, "quantity");
        }
        if (result.compareTo(LIMIT) >= 0) throw new WmsFieldException(MD_QUANTITY_RANGE, "quantity");
        return new UomModels.Conversion(request.quantity(), result.stripTrailingZeros().toPlainString(),
                base.getId().toString(), num.toString(), den.toString(), source.getRevision(),
                target.getRevision(), base.getRevision(), source.getCategory().getRevision());
    }

    private UomCategoryEntity lockCategory(long id) {
        return categories.lockById(id).orElseThrow(() -> new WmsException(UOM_CATEGORY_NOT_FOUND));
    }

    private UomEntity requireUnit(long id) {
        return units.findById(id).orElseThrow(() -> new WmsException(MD_UNIT_NOT_FOUND));
    }

    private boolean hasRatioDependents(long categoryId) {
        return units.existsByCategoryIdAndRefNumIsNotNullAndReferenceUnitFalseAndStatusNot(categoryId, VOID);
    }

    private static BigDecimal quantity(String value, int scale) {
        if (value == null || !value.matches("[0-9]+(\\.[0-9]+)?")) {
            throw new WmsFieldException(MD_QUANTITY_RANGE, "quantity");
        }
        var decimal = new BigDecimal(value).stripTrailingZeros();
        if (decimal.signum() <= 0 || decimal.compareTo(LIMIT) >= 0 || decimal.scale() > 12) throw new WmsFieldException(MD_QUANTITY_RANGE, "quantity");
        if (decimal.scale() > scale) throw new WmsFieldException(MD_SCALE_EXCEEDED, "quantity");
        return decimal;
    }

    private static Long ratio(String value, String field) {
        if (value == null) return null;
        if (!value.matches("[1-9][0-9]{0,17}")) throw new WmsFieldException(MD_UNIT_INVALID, field);
        return Long.valueOf(value);
    }

    private static long id(String value, String field) {
        if (value == null || !value.matches("[1-9][0-9]{0,18}")) throw new WmsFieldException(MD_UNIT_INVALID, field);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException overflow) {
            throw new WmsFieldException(MD_UNIT_INVALID, field);
        }
    }

    private static void text(String value, String field, int max) {
        if (value == null || value.isBlank() || value.codePointCount(0, value.length()) > max) {
            throw new WmsFieldException(MD_UNIT_INVALID, field);
        }
    }
}
