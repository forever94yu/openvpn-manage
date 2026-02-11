/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

import javax.servlet.http.HttpServletRequest;
import vpn.mzzcloud.cn.dto.auth.AuthTokenResponse;
import vpn.mzzcloud.cn.dto.auth.LoginRequest;
import vpn.mzzcloud.cn.dto.auth.LoginResponse;
import vpn.mzzcloud.cn.dto.auth.TwoFactorVerifyRequest;

public interface AuthService {

    /**
     * 处理登录鉴权流程。
     *
     * @param request 请求参数对象。
     * @param httpRequest 原始请求对象。
     *
     * @return 处理结果对象。
     */
    LoginResponse login(LoginRequest request, HttpServletRequest httpRequest);

    /**
     * 校验并处理输入数据。
     *
     * @param request 请求参数对象。
     * @param httpRequest 原始请求对象。
     *
     * @return 处理结果对象。
     */
    AuthTokenResponse verify2fa(TwoFactorVerifyRequest request, HttpServletRequest httpRequest);

    /**
     * 处理登录鉴权流程。
     *
     * @param refreshToken 刷新令牌。
     *
     * @return 处理结果对象。
     */
    AuthTokenResponse refresh(String refreshToken);

    /**
     * 处理登录鉴权流程。
     *
     * @param authHeader 输入参数。
     */
    void logout(String authHeader);
}

