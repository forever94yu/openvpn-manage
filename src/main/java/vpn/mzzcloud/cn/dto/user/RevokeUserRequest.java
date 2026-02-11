/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.user;

import javax.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RevokeUserRequest {

    // 文本字段。
    @Size(max = 128, message = "reason too long")
    private String reason;
}

