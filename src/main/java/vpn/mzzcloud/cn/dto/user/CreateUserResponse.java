/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.user;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserResponse {

    // 数值字段。
    private Long userId;
    // 用户名。
    private String username;
    // 数值字段。
    private Long profileId;
    // 文本字段。
    private String serialNo;
    // 文本字段。
    private String certCn;
    // 时间字段。
    private Instant profileExpiresAt;
}
