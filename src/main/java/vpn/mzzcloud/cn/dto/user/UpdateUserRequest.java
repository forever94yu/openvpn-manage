/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.user;

import javax.validation.constraints.Future;
import javax.validation.constraints.Size;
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
public class UpdateUserRequest {

    // 到期时间。
    @Future(message = "expiresAt must be in future")
    private Instant expiresAt;

    // 当前状态。
    private UserStatus status;

    // 备注信息。
    @Size(max = 255, message = "remark too long")
    private String remark;
}

