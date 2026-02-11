/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.user;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vpn.mzzcloud.cn.entity.UserStatus;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserItemResponse {

    // 主键标识。
    private Long id;
    // 用户名。
    private String username;
    // 显示名称。
    private String displayName;
    // 当前状态。
    private UserStatus status;
    // 时间字段。
    private Instant createdAt;
    // 到期时间。
    private Instant expiresAt;
    // 每月轮换日。
    private Integer rotationDay;
    // 最近轮换时间。
    private Instant lastRotatedAt;
    // 备注信息。
    private String remark;
}
