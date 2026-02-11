/**
 * ?????????????????
 */
package vpn.mzzcloud.cn.dto.admin;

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
public class UpdateAdminUsernameRequest {

    @NotBlank(message = "username is required")
    @Pattern(regexp = "^[a-zA-Z0-9._-]{3,64}$", message = "username format invalid")
    private String username;

    @NotBlank(message = "currentPassword is required")
    private String currentPassword;
}
