/**
 * 控制器：处理后台接口请求。
 */
package vpn.mzzcloud.cn.controller;

import javax.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vpn.mzzcloud.cn.dto.user.DownloadContent;
import vpn.mzzcloud.cn.service.VpnUserService;

@RestController
@RequestMapping("/api/download")
public class DownloadController {

    // 服务组件：负责业务能力编排。
    private final VpnUserService vpnUserService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param vpnUserService 输入参数。
     */
    public DownloadController(VpnUserService vpnUserService) {
        this.vpnUserService = vpnUserService;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param token 下载令牌。
     * @param request 请求参数对象。
     *
     * @return 处理结果对象。
     */
    @GetMapping("/{token}")
    public ResponseEntity<byte[]> download(@PathVariable String token, HttpServletRequest request) {
        DownloadContent download = vpnUserService.consumeDownloadToken(token, clientIp(request));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/x-openvpn-profile"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(download.getFilename()).build());
        return ResponseEntity.ok().headers(headers).body(download.getContent());
    }

    // 解析请求中的客户端地址。
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
