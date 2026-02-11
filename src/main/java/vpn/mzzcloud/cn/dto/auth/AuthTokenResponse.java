/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthTokenResponse {

    // 文本字段。
    private String accessToken;
    // 文本字段。
    private String refreshToken;
    // 数值字段。
    private long accessExpiresInSeconds;
    // 数值字段。
    private long refreshExpiresInSeconds;
    // 文本字段。
    private String tokenType;
}
