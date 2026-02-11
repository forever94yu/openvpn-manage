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
public class DownloadRecordItemResponse {

    // 主键标识。
    private Long id;
    // 数值字段。
    private Long userId;
    // 用户名。
    private String username;
    // 数值字段。
    private Long profileId;
    // 文本字段。
    private String certCn;
    // 令牌创建管理员。
    private String createdByAdmin;
    // 时间字段。
    private Instant tokenCreatedAt;
    // 到期时间。
    private Instant expiresAt;
    // 令牌实际使用时间。
    private Instant usedAt;
    // 客户端来源地址。
    private String clientIp;
    // 当前状态。
    private String status;
}
