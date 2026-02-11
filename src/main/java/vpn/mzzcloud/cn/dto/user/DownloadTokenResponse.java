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
public class DownloadTokenResponse {

    // 文本字段。
    private String token;
    // 文本字段。
    private String url;
    // 到期时间。
    private Instant expiresAt;
}
