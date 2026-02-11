/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.auth;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TwoFactorVerifyRequest {

    // 文本字段。
    @NotBlank(message = "challengeToken is required")
    private String challengeToken;

    // 文本字段。
    @NotBlank(message = "totpCode is required")
    @Pattern(regexp = "\\d{6}", message = "totpCode must be 6 digits")
    private String totpCode;
}

