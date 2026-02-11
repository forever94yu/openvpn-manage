/**
 * 安全组件：处理认证与鉴权逻辑。
 */
package vpn.mzzcloud.cn.security;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vpn.mzzcloud.cn.config.AppProperties;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Collections;

@Component
public class InternalTaskAuthenticationFilter extends OncePerRequestFilter {

    private final AppProperties appProperties;

    public InternalTaskAuthenticationFilter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!isInternalTaskPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!HttpMethod.POST.matches(request.getMethod())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }

        String token = request.getHeader("X-Internal-Token");
        String expected = appProperties.getInternalToken();
        if (expected == null || expected.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        expected = expected.trim();
        if (token != null) {
            token = token.trim();
        }

        String remoteAddr = request.getRemoteAddr();
        if (!isLoopback(remoteAddr)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        if (token == null || !expected.equals(token)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "internal-task",
                null,
                Collections.<SimpleGrantedAuthority>singletonList(new SimpleGrantedAuthority("ROLE_INTERNAL"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    private static boolean isInternalTaskPath(String path) {
        return path != null && path.startsWith("/internal/tasks");
    }

    private static boolean isLoopback(String remoteAddr) {
        if (remoteAddr == null || remoteAddr.trim().isEmpty()) {
            return false;
        }

        try {
            return InetAddress.getByName(remoteAddr).isLoopbackAddress();
        } catch (Exception ex) {
            return "127.0.0.1".equals(remoteAddr)
                    || "0:0:0:0:0:0:0:1".equals(remoteAddr)
                    || "::1".equals(remoteAddr);
        }
    }
}
