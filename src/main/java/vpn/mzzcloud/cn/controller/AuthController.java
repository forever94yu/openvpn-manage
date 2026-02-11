/**
 * 控制器：处理后台接口请求。
 */
package vpn.mzzcloud.cn.controller;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vpn.mzzcloud.cn.dto.auth.AuthTokenResponse;
import vpn.mzzcloud.cn.dto.auth.LoginRequest;
import vpn.mzzcloud.cn.dto.auth.LoginResponse;
import vpn.mzzcloud.cn.dto.auth.TokenRefreshRequest;
import vpn.mzzcloud.cn.dto.auth.TwoFactorVerifyRequest;
import vpn.mzzcloud.cn.dto.common.ApiResponse;
import vpn.mzzcloud.cn.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // 服务组件：负责业务能力编排。
    private final AuthService authService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param authService 输入参数。
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param request 请求参数对象。
     * @param httpRequest 原始请求对象。
     *
     * @return 统一接口响应数据。
     */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.ok(authService.login(request, httpRequest));
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param request 请求参数对象。
     * @param httpRequest 原始请求对象。
     *
     * @return 统一接口响应数据。
     */
    @PostMapping("/2fa/verify")
    public ApiResponse<AuthTokenResponse> verify2fa(@Valid @RequestBody TwoFactorVerifyRequest request,
                                                    HttpServletRequest httpRequest) {
        return ApiResponse.ok(authService.verify2fa(request, httpRequest));
    }

    /**
     * 处理鉴权相关逻辑。
     *
     * @param request 请求参数对象。
     *
     * @return 统一接口响应数据。
     */
    @PostMapping("/refresh")
    public ApiResponse<AuthTokenResponse> refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.getRefreshToken()));
    }

    // 处理鉴权相关逻辑。
    @PostMapping("/logout")
    public ApiResponse<String> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
        return ApiResponse.ok("Logged out", null);
    }
}

