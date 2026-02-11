/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.user;

import javax.validation.constraints.Future;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {

    // 用户名。
    @NotBlank(message = "username is required")
    @Pattern(regexp = "^[a-zA-Z0-9._-]{3,32}$", message = "username format invalid")
    private String username;

    // 显示名称。
    @NotBlank(message = "displayName is required")
    @Size(max = 128, message = "displayName too long")
    private String displayName;

    // 到期时间。
    @NotNull(message = "expiresAt is required")
    @Future(message = "expiresAt must be in future")
    private Instant expiresAt;

    // 每月轮换日。
    @NotNull(message = "rotationDay is required")
    @Min(value = 1, message = "rotationDay min 1")
    @Max(value = 28, message = "rotationDay max 28")
    private Integer rotationDay;

    // 备注信息。
    @Size(max = 255, message = "remark too long")
    private String remark;
}

