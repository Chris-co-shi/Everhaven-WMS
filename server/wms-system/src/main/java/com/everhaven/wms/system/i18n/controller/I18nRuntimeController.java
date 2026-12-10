package com.everhaven.wms.system.i18n.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.i18n.model.I18nBundle;
import com.everhaven.wms.system.i18n.service.I18nRuntimeResources;
import com.everhaven.wms.system.i18n.service.I18nRuntimeResources.Language;
import com.everhaven.wms.system.i18n.service.I18nRuntimeResources.Scope;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import tools.jackson.databind.json.JsonMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/** 发布语言目录和运行时译文，按响应表示支持条件请求。 */
@RestController
@RequestMapping("/i18n/runtime")
@RequiredArgsConstructor
public class I18nRuntimeController {
    private final I18nRuntimeResources resources;
    private final JsonMapper json;

    @GetMapping("/locales")
    public Result<List<Language>> locales() {
        return Result.success(resources.languages());
    }

    @GetMapping("/bootstrap")
    public ResponseEntity<Result<I18nBundle>> bootstrap(@RequestParam(name = "locale", required = false) String locale,
                                                        WebRequest request) {
        return deliver(locale, Scope.BOOTSTRAP, request);
    }

    @GetMapping("/bundle")
    public ResponseEntity<Result<I18nBundle>> bundle(@RequestParam(name = "locale", required = false) String locale,
                                                     WebRequest request) {
        return deliver(locale, Scope.APPLICATION, request);
    }

    private ResponseEntity<Result<I18nBundle>> deliver(String locale, Scope scope, WebRequest request) {
        var bundle = resources.bundle(locale, scope);
        var result = Result.success(bundle);
        String tag = "W/\"" + etag(bundle) + "\"";
        if (request.checkNotModified(tag)) {
            return ResponseEntity.status(304).eTag(tag).header("Cache-Control", "private, no-cache").build();
        }
        return ResponseEntity.ok().eTag(tag).header("Cache-Control", "private, no-cache").body(result);
    }

    private String etag(I18nBundle bundle) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(json.writeValueAsBytes(bundle)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("JDK 未提供 SHA-256", exception);
        }
    }
}
