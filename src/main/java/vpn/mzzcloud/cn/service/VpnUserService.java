/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

import org.springframework.data.domain.Pageable;
import vpn.mzzcloud.cn.dto.common.PageResponse;
import vpn.mzzcloud.cn.dto.user.CreateUserRequest;
import vpn.mzzcloud.cn.dto.user.CreateUserResponse;
import vpn.mzzcloud.cn.dto.user.DownloadContent;
import vpn.mzzcloud.cn.dto.user.DownloadTokenResponse;
import vpn.mzzcloud.cn.dto.user.UpdateUserRequest;
import vpn.mzzcloud.cn.dto.user.UserItemResponse;
import vpn.mzzcloud.cn.entity.UserStatus;

public interface VpnUserService {

    /**
     * 查询并返回业务数据。
     *
     * @param keyword 查询关键字。
     * @param status 状态筛选条件。
     * @param pageable 分页参数。
     *
     * @return 分页结果数据。
     */
    PageResponse<UserItemResponse> listUsers(String keyword, UserStatus status, Pageable pageable);

    /**
     * 创建并返回处理结果。
     *
     * @param request 请求参数对象。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     *
     * @return 处理结果对象。
     */
    CreateUserResponse createUser(CreateUserRequest request, String actor, String ip, String ua);

    /**
     * 更新目标业务数据。
     *
     * @param id 目标标识。
     * @param request 请求参数对象。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     *
     * @return 处理结果对象。
     */
    UserItemResponse updateUser(Long id, UpdateUserRequest request, String actor, String ip, String ua);

    /**
     * 吊销或失效目标数据。
     *
     * @param id 目标标识。
     * @param reason 操作原因说明。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     */
    void revokeUser(Long id, String reason, String actor, String ip, String ua);

    /**
     * 执行证书轮换处理。
     *
     * @param id 目标标识。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     */
    void rotateUser(Long id, String actor, String ip, String ua);

    /**
     * ????????????????????
     *
     * @param id ?????
     * @param actor ??????
     * @param ip ??????
     * @param ua ????????
     */
    void deleteUser(Long id, String actor, String ip, String ua);

    /**
     * 创建并返回处理结果。
     *
     * @param userId 用户标识。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     *
     * @return 处理结果对象。
     */
    DownloadTokenResponse createDownloadToken(Long userId, String actor, String ip, String ua);

    /**
     * 校验并处理输入数据。
     *
     * @param token 下载令牌。
     * @param clientIp 客户端来源地址。
     *
     * @return 二进制结果内容。
     */
    DownloadContent consumeDownloadToken(String token, String clientIp);
}
