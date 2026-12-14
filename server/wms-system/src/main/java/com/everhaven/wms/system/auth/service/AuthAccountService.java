package com.everhaven.wms.system.auth.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.auth.dto.AuthAccountPageParams;
import com.everhaven.wms.system.auth.dto.AuthAccountView;
import com.everhaven.wms.system.auth.dto.AuthPersonalAccountModels.Profile;
import com.everhaven.wms.system.auth.model.AuthAuditActor;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthSessionRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.ACCOUNT_NOT_FOUND;
import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.INCORRECT_CURRENT_PASSWORD;
import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.INVALID_ACCOUNT_INPUT;
import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.PROFILE_VERSION_CONFLICT;
import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.INVALID_PASSWORD_LENGTH;

/**
 * 供受信任的内部调用方维护账号。账号状态、密码与相关会话在同一事务内更新。
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthAccountService {

    private final AuthUserRepository users;
    private final AuthUserRoleRepository assignments;
    private final AuthAdministratorGuard administratorGuard;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder passwords;
    private final AuthAuditEventRepository audit;
    private final AuthSecurityAuditService managementAudit;
    private final AuthenticationManager authentication;

    @Value("${wms.auth.temporary-password-minutes:1440}")
    private long temporaryPasswordMinutes;

    @Transactional
    public AuthAccountView create(String username, String displayName, String password, String actor) {
        return createAccount(username, displayName, password, false, actor, null, null, null);
    }

    @Transactional
    public AuthAccountView createTemporary(String username, String displayName, String password, String actor) {
        return createAccount(username, displayName, password, true, actor, null, null, null);
    }

    @Transactional
    public AuthAccountView createTemporary(String username, String displayName, String password, String actor,
                                           String employeeNumber, String email, String note) {
        return createAccount(username, displayName, password, true, actor, employeeNumber, email, note);
    }

    private AuthAccountView createAccount(String username, String displayName, String password, boolean temporary,
                                          String actor, String employeeNumber, String email, String note) {
        String normalizedUsername = AuthUserEntity.normalizeUsername(username);
        if (normalizedUsername.isEmpty() || normalizedUsername.length() > AuthUserEntity.USERNAME_MAX_LENGTH) {
            throw new WmsFieldException(INVALID_ACCOUNT_INPUT, "username");
        }
        String name = requiredText(displayName, AuthUserEntity.DISPLAY_NAME_MAX_LENGTH, "displayName");
        String operator = requiredText(actor, 128, "actor");
        String passwordHash = encode(password);
        var now = now();
        var account = AuthUserEntity.create(normalizedUsername, name, passwordHash, temporary, now, operator);
        account.updateProfile(name, optionalText(employeeNumber, 64, "employeeNumber"), optionalEmail(email),
                optionalText(note, 1000, "note"), now, operator);
        users.save(account);
        record("ACCOUNT_CREATED", account.getId(), operator, now);
        return view(account);
    }

    @Transactional
    public void completePasswordChange(String username, String temporaryPassword, String newPassword) {
        administratorGuard.lock();
        var verified = AuthUserDetailsService.authenticate(authentication, username, temporaryPassword);
        var user = users.findById(verified.userId()).orElseThrow(AuthAccountService::invalidCredentials);
        var credential = user.getCredential();
        var now = now();
        if (!user.isEnabled() || credential == null || !credential.isMustChangePassword()
                || !credential.getPasswordChangedAt().plusMinutes(temporaryPasswordMinutes).isAfter(now)) {
            throw invalidCredentials();
        }
        if (temporaryPassword.equals(newPassword)) {
            throw new WmsFieldException(INVALID_ACCOUNT_INPUT, "newPassword");
        }
        String operator = user.getId().toString();
        user.resetPassword(encode(newPassword), false, now, operator);
        sessions.revokeActiveForUser(user.getId(), operator, "PASSWORD_CHANGED", now);
        record("PASSWORD_CHANGED", user.getId(), operator, now);
    }

    private static BadCredentialsException invalidCredentials() {
        return new BadCredentialsException(AuthRequestErrorCode.INVALID_CREDENTIALS.code());
    }

    public AuthAccountView get(Long userId) {
        var account = users.findById(userId).orElseThrow(() -> new WmsException(ACCOUNT_NOT_FOUND));
        return detailedViews(List.of(account)).getFirst();
    }

    public PageResult<AuthAccountView> page(PageQuery<AuthAccountPageParams> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        AuthAccountPageParams params = query.params();
        String keyword = AuthUserEntity.normalizeUsername(params == null ? null : params.username());
        Boolean enabled = params == null ? null : params.enabled();
        String profileKeyword = AuthUserEntity.normalizeUsername(params == null ? null : params.keyword());
        Boolean mustChangePassword = params == null ? null : params.mustChangePassword();
        var request = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize());
        var page = users.search(keyword.isEmpty() ? null : keyword, enabled,
                profileKeyword.isEmpty() ? null : profileKeyword, mustChangePassword, request);
        return new PageResult<>(detailedViews(page.getContent()), query.pageNo(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional
    public AuthAccountView updateDisplayName(Long userId, String displayName, String actor) {
        String name = requiredText(displayName, AuthUserEntity.DISPLAY_NAME_MAX_LENGTH, "displayName");
        String operator = requiredText(actor, 128, "actor");
        var account = lockAccount(userId);
        var now = now();
        if (account.updateDisplayName(name, now, operator)) {
            record("ACCOUNT_PROFILE_UPDATED", userId, operator, now);
        }
        return view(account);
    }

    @Transactional
    public AuthAccountView saveProfile(Long userId, String expectedVersion, String displayName, String employeeNumber,
                                       String email, String note, String actor) {
        var account = lockAccount(userId);
        requireVersion(account, expectedVersion);
        var now = now();
        if (account.updateProfile(requiredText(displayName, AuthUserEntity.DISPLAY_NAME_MAX_LENGTH, "displayName"),
                optionalText(employeeNumber, 64, "employeeNumber"), optionalEmail(email), optionalText(note, 1000, "note"), now, actor)) {
            managementAudit.recordManagementSuccess("ACCOUNT_PROFILE_UPDATED", "USER", userId, actor, now,
                    Map.of("version", Long.toString(account.getVersion())));
        }
        return view(account);
    }

    public Profile personalProfile(long userId) {
        return profile(users.findById(userId).orElseThrow(() -> new WmsException(ACCOUNT_NOT_FOUND)));
    }

    @Transactional
    public Profile updatePersonalContact(long userId, String expectedVersion, String email) {
        var account = lockAccount(userId);
        requireVersion(account, expectedVersion);
        var now = now();
        String actor = Long.toString(userId);
        if (account.updateProfile(account.getDisplayName(), account.getEmployeeNumber(), optionalEmail(email),
                account.getNote(), now, actor)) {
            managementAudit.recordManagementSuccess("ACCOUNT_CONTACT_UPDATED", "USER", userId, actor, now,
                    Map.of("version", Long.toString(account.getVersion())));
        }
        return profile(account);
    }

    @Transactional
    public void changeOwnPassword(long userId, String currentPassword, String newPassword) {
        administratorGuard.lock();
        var account = lockAccount(userId);
        if (!account.canSignIn() || currentPassword == null || currentPassword.length() > 1024
                || !passwords.matches(currentPassword, account.getCredential().getPasswordHash())) {
            throw new WmsFieldException(INCORRECT_CURRENT_PASSWORD, "currentPassword");
        }
        if (currentPassword.equals(newPassword)) {
            throw new WmsFieldException(INVALID_ACCOUNT_INPUT, "newPassword");
        }
        var now = now();
        String actor = Long.toString(userId);
        account.resetPassword(encode(newPassword), false, now, actor);
        sessions.revokeActiveForUser(userId, actor, "PASSWORD_CHANGED", now);
        record("PASSWORD_CHANGED", userId, actor, now);
    }

    @Transactional
    public AuthAccountView setEnabled(Long userId, Boolean enabled, String actor) {
        if (enabled == null) {
            throw new WmsException(INVALID_ACCOUNT_INPUT);
        }
        String operator = requiredText(actor, 128, "actor");
        boolean hadAdministrator = administratorGuard.lockAndHasAdministrator();
        var account = lockAccount(userId);
        administratorGuard.protectSystemAdministratorAccount(userId, operator);
        var now = now();
        boolean changed = account.setEnabled(enabled, now, operator);
        if (changed) {
            administratorGuard.requirePreserved(hadAdministrator);
            String eventType = enabled ? "ACCOUNT_ENABLED" : "ACCOUNT_DISABLED";
            if (!enabled) {
                sessions.revokeActiveForUser(userId, operator, eventType, now);
            }
            record(eventType, userId, operator, now);
        }
        return view(account);
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword, boolean mustChangePassword, String actor) {
        String operator = requiredText(actor, 128, "actor");
        String passwordHash = encode(newPassword);
        boolean hadAdministrator = administratorGuard.lockAndHasAdministrator();
        var account = lockAccount(userId);
        administratorGuard.protectSystemAdministratorAccount(userId, operator);
        var now = now();
        account.resetPassword(passwordHash, mustChangePassword, now, operator);
        administratorGuard.requirePreserved(hadAdministrator);
        sessions.revokeActiveForUser(userId, operator, "PASSWORD_RESET", now);
        record("PASSWORD_RESET", userId, operator, now);
    }

    private void record(String eventType, Long userId, String actor, OffsetDateTime now) {
        audit.save(AuthAuditEventEntity.accountSuccess(eventType, userId, AuthAuditActor.current(actor), now));
    }

    private AuthUserEntity lockAccount(Long userId) {
        return users.findForUpdate(userId).orElseThrow(() -> new WmsException(ACCOUNT_NOT_FOUND));
    }

    private String encode(String password) {
        int length = password == null ? 0 : password.codePointCount(0, password.length());
        if (length < 15 || length > 128) {
            throw new WmsException(INVALID_PASSWORD_LENGTH);
        }
        return passwords.encode(password);
    }

    private static String requiredText(String value, int maxLength, String field) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isEmpty() || normalized.length() > maxLength) {
            throw new WmsFieldException(INVALID_ACCOUNT_INPUT, field);
        }
        return normalized;
    }

    private static void requireVersion(AuthUserEntity account, String version) {
        if (version == null) {
            throw new WmsException(INVALID_ACCOUNT_INPUT);
        }
        if (!Long.toString(account.getVersion()).equals(version)) {
            throw new WmsException(PROFILE_VERSION_CONFLICT);
        }
    }

    private static String optionalText(String value, int limit, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requiredText(value, limit, field);
    }

    private static String optionalEmail(String value) {
        String email = optionalText(value, 254, "email");
        if (email != null && !email.matches("[^@\\s]+@[^@\\s]+")) {
            throw new WmsFieldException(INVALID_ACCOUNT_INPUT, "email");
        }
        return email;
    }

    private static Profile profile(AuthUserEntity account) {
        return new Profile(account.getUsername(), account.getDisplayName(), account.getEmployeeNumber(),
                account.getEmail(), Long.toString(account.getVersion()));
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }

    private List<AuthAccountView> detailedViews(List<AuthUserEntity> accounts) {
        if (accounts.isEmpty()) return List.of();
        var ids = accounts.stream().map(AuthUserEntity::getId).toList();
        var roleNames = assignments.findEnabledRoleNames(ids).stream().collect(Collectors.groupingBy(
                AuthUserRoleRepository.RoleName::getUserId,
                Collectors.mapping(AuthUserRoleRepository.RoleName::getName, Collectors.toList())));
        var lastLogins = audit.findLastSuccessfulLogins(ids.stream().map(String::valueOf).toList()).stream()
                .collect(Collectors.toMap(AuthAuditEventRepository.LastLogin::getUserId,
                        AuthAuditEventRepository.LastLogin::getOccurredAt));
        return accounts.stream().map(account -> view(account, roleNames.getOrDefault(account.getId(), List.of()),
                lastLogins.get(account.getId().toString()))).toList();
    }

    private static AuthAccountView view(AuthUserEntity user) {
        return view(user, List.of(), null);
    }

    private static AuthAccountView view(AuthUserEntity user, List<String> roleNames, OffsetDateTime lastLogin) {
        return new AuthAccountView(user.getId().toString(), user.getUsername(), user.getDisplayName(), user.isEnabled(),
                user.getCreatedAt(), user.getCreatedBy(), user.getUpdatedAt(), user.getUpdatedBy(),
                user.getEmployeeNumber(), user.getEmail(), user.getNote(), Long.toString(user.getVersion()),
                user.getCredential() != null && user.getCredential().isMustChangePassword(), roleNames, lastLogin);
    }
}
