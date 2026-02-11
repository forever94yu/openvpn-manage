/**
 * 控制器：处理后台接口请求。
 */
package vpn.mzzcloud.cn.controller;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vpn.mzzcloud.cn.dto.common.ApiResponse;
import vpn.mzzcloud.cn.dto.common.PageResponse;
import vpn.mzzcloud.cn.dto.user.CreateUserRequest;
import vpn.mzzcloud.cn.dto.user.CreateUserResponse;
import vpn.mzzcloud.cn.dto.user.DownloadTokenResponse;
import vpn.mzzcloud.cn.dto.user.RevokeUserRequest;
import vpn.mzzcloud.cn.dto.user.UpdateUserRequest;
import vpn.mzzcloud.cn.dto.user.UserItemResponse;
import vpn.mzzcloud.cn.entity.UserStatus;
import vpn.mzzcloud.cn.service.VpnUserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    // 服务组件：负责业务能力编排。
    private final VpnUserService vpnUserService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param vpnUserService 输入参数。
     */
    public UserController(VpnUserService vpnUserService) {
        this.vpnUserService = vpnUserService;
    }

    // 查询并返回结果。
    @GetMapping
    public ApiResponse<PageResponse<UserItemResponse>> list(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ApiResponse.ok(vpnUserService.listUsers(keyword, status, pageable));
    }

    /**
     * 创建并返回结果。
     *
     * @param request 请求参数对象。
     * @param authentication 认证信息。
     * @param httpRequest 原始请求对象。
     *
     * @return 统一接口响应数据。
     */
    @PostMapping
    public ApiResponse<CreateUserResponse> create(@Valid @RequestBody CreateUserRequest request,
                                                   Authentication authentication,
                                                   HttpServletRequest httpRequest) {
        return ApiResponse.ok(vpnUserService.createUser(request,
                authentication.getName(),
                clientIp(httpRequest),
                httpRequest.getHeader("User-Agent")));
    }

    /**
     * 更新目标数据。
     *
     * @param id 目标标识。
     * @param request 请求参数对象。
     * @param authentication 认证信息。
     * @param httpRequest 原始请求对象。
     *
     * @return 统一接口响应数据。
     */
    @PutMapping("/{id}")
    public ApiResponse<UserItemResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody UpdateUserRequest request,
                                                Authentication authentication,
                                                HttpServletRequest httpRequest) {
        return ApiResponse.ok(vpnUserService.updateUser(id, request,
                authentication.getName(),
                clientIp(httpRequest),
                httpRequest.getHeader("User-Agent")));
    }

    // 删除或失效目标数据。
    @PostMapping("/{id}/revoke")
    public ApiResponse<String> revoke(@PathVariable Long id,
                                      @Valid @RequestBody(required = false) RevokeUserRequest request,
                                      Authentication authentication,
                                      HttpServletRequest httpRequest) {
        String reason = request == null ? "MANUAL_REVOKE" : request.getReason();
        vpnUserService.revokeUser(id,
                reason,
                authentication.getName(),
                clientIp(httpRequest),
                httpRequest.getHeader("User-Agent"));
        return ApiResponse.ok("User revoked", null);
    }

    /**
     * 执行证书轮换处理。
     *
     * @param id 目标标识。
     * @param authentication 认证信息。
     * @param httpRequest 原始请求对象。
     *
     * @return 统一接口响应数据。
     */
    @PostMapping("/{id}/rotate")
    public ApiResponse<String> rotate(@PathVariable Long id,
                                      Authentication authentication,
                                      HttpServletRequest httpRequest) {
        vpnUserService.rotateUser(id,
                authentication.getName(),
                clientIp(httpRequest),
                httpRequest.getHeader("User-Agent"));
        return ApiResponse.ok("User rotated", null);
    }

    /**
     * ?????
     *
     * @param id ?????
     * @param authentication ?????
     * @param httpRequest ???????
     *
     * @return ?????????
     */
    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable Long id,
                                     Authentication authentication,
                                     HttpServletRequest httpRequest) {
        vpnUserService.deleteUser(id,
                authentication.getName(),
                clientIp(httpRequest),
                httpRequest.getHeader("User-Agent"));
        return ApiResponse.ok("User deleted", null);
    }

    /**
     * 创建并返回结果。
     *
     * @param id 目标标识。
     * @param authentication 认证信息。
     * @param httpRequest 原始请求对象。
     *
     * @return 统一接口响应数据。
     */
    @PostMapping("/{id}/download-token")
    public ApiResponse<DownloadTokenResponse> createDownloadToken(@PathVariable Long id,
                                                                  Authentication authentication,
                                                                  HttpServletRequest httpRequest) {
        return ApiResponse.ok(vpnUserService.createDownloadToken(id,
                authentication.getName(),
                clientIp(httpRequest),
                httpRequest.getHeader("User-Agent")));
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

