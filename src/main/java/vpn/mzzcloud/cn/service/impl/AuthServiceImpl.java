/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import javax.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vpn.mzzcloud.cn.config.AppProperties;
import vpn.mzzcloud.cn.dto.auth.AuthTokenResponse;
import vpn.mzzcloud.cn.dto.auth.LoginRequest;
import vpn.mzzcloud.cn.dto.auth.LoginResponse;
import vpn.mzzcloud.cn.dto.auth.TwoFactorVerifyRequest;
import vpn.mzzcloud.cn.entity.AdminUser;
import vpn.mzzcloud.cn.exception.UnauthorizedException;
import vpn.mzzcloud.cn.repository.AdminUserRepository;
import vpn.mzzcloud.cn.security.JwtService;
import vpn.mzzcloud.cn.service.AuditService;
import vpn.mzzcloud.cn.service.AuthService;
import vpn.mzzcloud.cn.service.CryptoService;
import vpn.mzzcloud.cn.service.TotpService;

import java.time.Instant;

@Service
public class AuthServiceImpl implements AuthService {

    // 业务字段数据。
    private final AuthenticationManager authenticationManager;
    // 仓储组件：负责数据库查询与持久化。
    private final AdminUserRepository adminUserRepository;
    // 服务组件：负责业务能力编排。
    private final JwtService jwtService;
    // 服务组件：负责业务能力编排。
    private final TotpService totpService;
    // 服务组件：负责业务能力编排。
    private final CryptoService cryptoService;
    // 服务组件：负责业务能力编排。
    private final AuditService auditService;
    // 配置组件：提供系统运行参数。
    private final AppProperties appProperties;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param authenticationManager 输入参数。
     * @param adminUserRepository 输入参数。
     * @param jwtService 输入参数。
     * @param totpService 输入参数。
     * @param cryptoService 输入参数。
     * @param auditService 输入参数。
     * @param appProperties 输入参数。
     */
    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           AdminUserRepository adminUserRepository,
                           JwtService jwtService,
                           TotpService totpService,
                           CryptoService cryptoService,
                           AuditService auditService,
                           AppProperties appProperties) {
        this.authenticationManager = authenticationManager;
        this.adminUserRepository = adminUserRepository;
        this.jwtService = jwtService;
        this.totpService = totpService;
        this.cryptoService = cryptoService;
        this.auditService = auditService;
        this.appProperties = appProperties;
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param request 请求参数对象。
     * @param httpRequest 原始请求对象。
     *
     * @return 处理结果对象。
     */
    @Override
    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        AdminUser adminUser = adminUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Invalid username or password"));

        String ip = clientIp(httpRequest);
        String ua = httpRequest.getHeader("User-Agent");

        if (adminUser.getLockUntil() != null && adminUser.getLockUntil().isAfter(Instant.now())) {
            auditService.log(request.getUsername(), "LOGIN_PASSWORD", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "LOCKED", null);
            throw new UnauthorizedException("Account temporarily locked");
        }

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
            adminUser.setFailedAttempts(0);
            adminUser.setLockUntil(null);
            adminUserRepository.save(adminUser);
        } catch (BadCredentialsException | LockedException | DisabledException ex) {
            int failedAttempts = (adminUser.getFailedAttempts() == null ? 0 : adminUser.getFailedAttempts()) + 1;
            adminUser.setFailedAttempts(failedAttempts);
            if (failedAttempts >= appProperties.getSecurity().getMaxFailedAttempts()) {
                adminUser.setLockUntil(Instant.now().plusSeconds(appProperties.getSecurity().getLockMinutes() * 60));
            }
            adminUserRepository.save(adminUser);
            auditService.log(request.getUsername(), "LOGIN_PASSWORD", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "FAIL", null);
            throw new UnauthorizedException("Invalid username or password");
        }

        String challengeToken = jwtService.generateChallengeToken(request.getUsername());
        auditService.log(request.getUsername(), "LOGIN_PASSWORD", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "PASS", null);
        return new LoginResponse(challengeToken, request.getUsername(), appProperties.getSecurity().getChallengeTtlSeconds());
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param request 请求参数对象。
     * @param httpRequest 原始请求对象。
     *
     * @return 处理结果对象。
     */
    @Override
    @Transactional
    public AuthTokenResponse verify2fa(TwoFactorVerifyRequest request, HttpServletRequest httpRequest) {
        Jws<Claims> claims;
        try {
            claims = jwtService.parse(request.getChallengeToken());
        } catch (Exception ex) {
            throw new UnauthorizedException("Invalid challenge token");
        }

        if (!"challenge".equals(claims.getBody().get("type", String.class))) {
            throw new UnauthorizedException("Invalid challenge token type");
        }

        String username = claims.getBody().getSubject();
        AdminUser adminUser = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Admin not found"));

        String secret = cryptoService.decrypt(adminUser.getTotpSecretEnc());
        if (!totpService.verify(secret, request.getTotpCode(), 1)) {
            auditService.log(username, "LOGIN_2FA", "ADMIN_USER", String.valueOf(adminUser.getId()), clientIp(httpRequest), httpRequest.getHeader("User-Agent"), "FAIL", null);
            throw new UnauthorizedException("Invalid TOTP code");
        }

        adminUser.setLastLoginAt(Instant.now());
        adminUserRepository.save(adminUser);

        String accessToken = jwtService.generateAccessToken(username);
        String refreshToken = jwtService.generateRefreshToken(username);
        auditService.log(username, "LOGIN_2FA", "ADMIN_USER", String.valueOf(adminUser.getId()), clientIp(httpRequest), httpRequest.getHeader("User-Agent"), "PASS", null);

        return new AuthTokenResponse(
                accessToken,
                refreshToken,
                appProperties.getSecurity().getAccessTtlSeconds(),
                appProperties.getSecurity().getRefreshTtlSeconds(),
                "Bearer"
        );
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param refreshToken 刷新令牌。
     *
     * @return 处理结果对象。
     */
    @Override
    public AuthTokenResponse refresh(String refreshToken) {
        Jws<Claims> claims;
        try {
            claims = jwtService.parse(refreshToken);
        } catch (Exception ex) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        if (!"refresh".equals(claims.getBody().get("type", String.class))) {
            throw new UnauthorizedException("Invalid token type");
        }

        String username = claims.getBody().getSubject();
        String accessToken = jwtService.generateAccessToken(username);
        String newRefresh = jwtService.generateRefreshToken(username);

        return new AuthTokenResponse(
                accessToken,
                newRefresh,
                appProperties.getSecurity().getAccessTtlSeconds(),
                appProperties.getSecurity().getRefreshTtlSeconds(),
                "Bearer"
        );
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param authHeader 输入参数。
     */
    @Override
    public void logout(String authHeader) {
    }

    // 解析请求中的客户端地址。
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

