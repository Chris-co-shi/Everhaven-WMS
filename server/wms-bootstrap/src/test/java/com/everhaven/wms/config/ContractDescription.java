package com.everhaven.wms.config;

import com.everhaven.core.entity.Result;
import com.everhaven.wms.common.web.RequestCorrelation;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.CookieParameter;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 为 Springdoc 补充 Jackson 字符串精度、Core 信封、可空字段和过滤链的响应语义。 */
final class ContractDescription implements OpenApiCustomizer {
    private static final String REF = "#/components/schemas/";
    private static final Set<String> COOKIE_ROUTES = Set.of("/auth/login", "/auth/refresh", "/auth/logout");
    private static final Set<String> PUBLIC_RESOURCES = Set.of(
            "/i18n/runtime/locales", "/i18n/runtime/bootstrap", "/system/preferences/startup");
    private static final Set<String> BUNDLES = Set.of("/i18n/runtime/bootstrap", "/i18n/runtime/bundle");
    private static final Set<String> MENU_NULLABLE = Set.of("parentId", "routeName", "icon", "permissionCode");

    ContractDescription() {
        org.springdoc.core.utils.SpringDocUtils.getConfig().replaceWithSchema(BigDecimal.class,
                new StringSchema().pattern("^-?[0-9]+(\\.[0-9]+)?$"));
    }

    @Override
    public void customise(OpenAPI api) {
        var components = api.getComponents();
        components.addSecuritySchemes("bearer", new SecurityScheme().type(SecurityScheme.Type.HTTP)
                .scheme("bearer").bearerFormat("JWT"));
        var schemas = components.getSchemas();
        var errors = ModelConverters.getInstance(true).readAllAsResolvedSchema(WmsExceptionHandler.FieldErrors.class);
        schemas.putAll(errors.referencedSchemas);
        schemas.forEach(ContractDescription::describeFields);
        var failure = new ObjectSchema()
                .addProperty("code", new StringSchema().not(new StringSchema()._enum(List.of(Result.SUCCESS_CODE))))
                .addProperty("message", new StringSchema())
                .addProperty("data", nullable(new Schema<>().$ref(REF + errors.schema.getName())));
        failure.setRequired(List.of("code", "message", "data"));
        components.addSchemas("WmsFailure", failure);
        api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, op) -> {
            op.setOperationId(method.name().toLowerCase(java.util.Locale.ROOT) + path.replace("/", "_")
                    .replace("{", "").replace("}", "").replace("-", "_"));
            describeOperation(path, op);
        }));
    }

    private static void describeOperation(String path, Operation op) {
        if (op.getParameters() != null) op.getParameters().forEach(p -> {
            if ("int64".equals(p.getSchema().getFormat())) p.setSchema(integerString());
        });
        var responses = op.getResponses();
        var rejection = new Schema<>().$ref(REF + "WmsFailure");
        if (responses.containsKey("200")) {
            var ok = responses.get("200").getContent().get("application/json");
            ok.setSchema(new ComposedSchema().addOneOfItem(ok.getSchema()).addOneOfItem(rejection));
        } else {
            // 创建账号、角色成功为 201，业务拒绝仍为 200。
            responses.addApiResponse("200", errorResponse(rejection, "业务拒绝"));
        }
        for (String status : List.of("400", "500")) {
            responses.addApiResponse(status, errorResponse(rejection, status.equals("400") ? "请求解析或绑定失败" : "内部错误"));
        }
        if (COOKIE_ROUTES.contains(path) || path.equals("/auth/password/complete")) {
            responses.addApiResponse("401", errorResponse(rejection, "凭据无效"));
            if (path.equals("/auth/login") || path.equals("/auth/password/complete")) {
                responses.addApiResponse("429", errorResponse(rejection, "认证请求受限"));
            }
            if (COOKIE_ROUTES.contains(path)) {
                if (op.getParameters() != null) op.getParameters().removeIf(p -> "WMS_REFRESH".equals(p.getName()));
                op.addParametersItem(new CookieParameter().name("WMS_REFRESH").schema(new StringSchema())
                        .description("由浏览器管理的 HttpOnly 会话凭据"));
                op.addParametersItem(new HeaderParameter().name("X-WMS-CSRF").required(true)
                        .schema(new StringSchema()._enum(List.of("1"))));
                responses.addApiResponse("403", new ApiResponse().description("浏览器请求来源无效或缺少 CSRF 请求头"));
                responses.get("200").addHeaderObject("Set-Cookie", new Header().schema(new StringSchema())
                        .description("认证成功后签发、轮换或清除 Web 会话 Cookie"));
                if (!path.equals("/auth/login")) {
                    responses.get("401").addHeaderObject("Set-Cookie", new Header().required(true)
                            .schema(new StringSchema()).description("清除无效 Web 会话 Cookie"));
                }
            }
        } else if (!PUBLIC_RESOURCES.contains(path)) {
            op.addSecurityItem(new SecurityRequirement().addList("bearer"));
            responses.addApiResponse("401", new ApiResponse().description("缺少有效会话"));
            responses.addApiResponse("403", new ApiResponse().description("权限不足"));
        }
        if (BUNDLES.contains(path)) {
            op.addParametersItem(new HeaderParameter().name("If-None-Match").schema(new StringSchema()));
            responses.addApiResponse("304", new ApiResponse().description("资源未变化"));
            for (String status : List.of("200", "304")) {
                responses.get(status).addHeaderObject("ETag", new Header().schema(new StringSchema()));
                responses.get(status).addHeaderObject("Cache-Control", new Header().schema(new StringSchema()));
            }
        }
        if (path.startsWith("/i18n/messages")) {
            responses.addApiResponse("404", errorResponse(rejection, "消息不存在"));
            responses.addApiResponse("409", errorResponse(rejection, "消息或版本冲突"));
        }
        responses.values().forEach(r -> r.addHeaderObject(RequestCorrelation.HEADER,
                new Header().required(true).schema(new StringSchema().format("uuid"))));
    }

    private static ApiResponse errorResponse(Schema<?> schema, String description) {
        return new ApiResponse().description(description).content(new Content()
                .addMediaType("application/json", new MediaType().schema(schema)));
    }

    private static Schema<?> integerString() {
        return new StringSchema().pattern("^-?[0-9]+$");
    }

    private static Schema<?> nullable(Schema<?> value) {
        return new ComposedSchema().addAnyOfItem(value).addAnyOfItem(new JsonSchema().types(Set.of("null")));
    }

    private static void describeFields(String name, Schema<?> schema) {
        Map<String, Schema> fields = schema.getProperties();
        if (fields == null) return;
        var required = new ArrayList<>(fields.keySet());
        if (name.startsWith("com.everhaven.core.entity.Result")) {
            fields.put("code", new StringSchema()._enum(List.of(Result.SUCCESS_CODE)));
            if (name.endsWith("Java.lang.Void")) fields.put("data", new JsonSchema().types(Set.of("null")));
        } else if (name.startsWith("com.everhaven.core.entity.PageQuery")) {
            required.remove("params");
            fields.put("params", nullable(fields.get("params")));
            fields.get("pageNo").setMinimum(BigDecimal.ONE);
            fields.get("pageSize").setMinimum(BigDecimal.ONE);
            fields.get("pageSize").setMaximum(BigDecimal.valueOf(100));
        } else if (!name.startsWith("com.everhaven.core.entity.PageResult")) {
            for (var field : List.of("version", "expectedVersion", "id", "userId", "actorId")) {
                if (fields.containsKey(field) && "int64".equals(fields.get(field).getFormat()))
                    fields.put(field, integerString());
            }
            if (name.endsWith(".AuthLoginResponse")) fields.put("tokenType", new StringSchema()._enum(List.of("Bearer")));
            if (name.endsWith(".UomModels.Save")) schema.setAdditionalProperties(false);
            var optional = optionalFields(name, fields);
            required.removeAll(optional);
            for (var field : optional) fields.put(field, nullable(fields.get(field)));
            for (var field : nullableResponseFields(name)) fields.put(field, nullable(fields.get(field)));
        }
        schema.setRequired(required);
    }

    private static List<String> optionalFields(String name, Map<String, Schema> fields) {
        if (name.endsWith(".PreferenceModels.Change")) return List.copyOf(fields.keySet());
        if (name.endsWith(".PreferenceModels.Reset")) return List.of("expectedVersion");
        if (name.endsWith(".PreferenceModels.Values")) return List.copyOf(fields.keySet());
        if (name.endsWith(".Filter") || name.endsWith("PageParams") || name.endsWith(".DirectorySearch"))
            return List.copyOf(fields.keySet());
        if (name.endsWith(".CreateLocale")) return List.of("defaultLocale", "enabled", "sortOrder");
        if (name.endsWith(".UpdateMessage")) return List.of("context");
        if (name.endsWith(".CreateMessage")) return List.of("context", "enabled");
        if (name.endsWith(".AuthAdminRequests.CreateAccount") || name.endsWith(".AuthAdminRequests.SaveProfile"))
            return List.of("employeeNumber", "email", "note");
        if (name.endsWith(".AuthPersonalAccountModels.UpdateContact")) return List.of("email");
        if (name.endsWith(".AuthRoleModels.UpdateRole") || name.endsWith(".AuthRoleModels.SetRoleEnabled"))
            return List.of("version");
        if (name.endsWith(".EnterpriseProfileService.Change")) return List.of("shortName");
        if (name.endsWith(".UomOperations.HistoryFilter") || name.endsWith(".UomModels.Search")) return List.copyOf(fields.keySet());
        if (name.endsWith(".UomModels.Save")) return List.of("id", "revision", "symbol", "refNum", "refDen");
        if (name.endsWith(".UomCategorySaveRequest")) return List.of("id", "revision");
        return List.of();
    }

    private static List<String> nullableResponseFields(String name) {
        if (name.endsWith(".UomOperations.Receipt")) return List.of("status");
        if (name.endsWith(".UomOperations.CatalogSnapshot"))
            return List.of("categoryId", "symbol", "defaultScale", "referenceUnit", "refNum", "refDen");
        if (name.endsWith(".UomOperations.HistoryEntry")) return List.of("reason", "before", "after");
        if (name.endsWith(".UomModels.View")) return List.of("symbol", "refNum", "refDen");
        if (name.endsWith(".I18nBundle")) return List.of("requestedLocale");
        if (name.endsWith(".PreferenceModels.View")) return List.of("version");
        if (name.endsWith(".AuthMenuModels.MenuView")) return List.copyOf(MENU_NULLABLE);
        if (name.endsWith(".AuthAccountView")) return List.of("employeeNumber", "email", "note", "lastSuccessfulLogin");
        if (name.endsWith(".AuthPersonalAccountModels.Profile")) return List.of("employeeNumber", "email");
        if (name.endsWith(".EnterpriseProfileService.View")) return List.of("name", "shortName");
        if (name.endsWith(".AuthManagementSessionModels.Session")) return List.of("revokedAt", "loginIp", "loginUserAgent");
        if (name.endsWith(".MessageSummary")) return List.of("context", "sourceLocale", "sourceText", "targetText");
        if (name.endsWith(".MessageDetail")) return List.of("context");
        if (name.endsWith(".AuthLoginAuditModels.Entry"))
            return List.of("userId", "username", "sessionId", "sourceIp", "userAgent", "requestId");
        if (name.endsWith(".AuthSecurityAuditModels.Entry"))
            return List.of("actorSubject", "targetId", "targetType", "requestId", "actorUsername",
                    "targetLabel", "roleLabel", "sessionId");
        return List.of();
    }
}
