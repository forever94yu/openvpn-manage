/**
 * 安全组件：处理认证与鉴权逻辑。
 */
package vpn.mzzcloud.cn.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.config.AppProperties;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class JwtService {

    // 配置组件：提供系统运行参数。
    private final AppProperties appProperties;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param appProperties 输入参数。
     */
    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * 创建并返回处理结果。
     *
     * @param username 用户名。
     *
     * @return 字符串结果。
     */
    public String generateAccessToken(String username) {
        Map<String, Object> claims = new HashMap<String, Object>();
        claims.put("type", "access");
        return generateToken(username, appProperties.getSecurity().getAccessTtlSeconds(), claims);
    }

    /**
     * 创建并返回处理结果。
     *
     * @param username 用户名。
     *
     * @return 字符串结果。
     */
    public String generateRefreshToken(String username) {
        Map<String, Object> claims = new HashMap<String, Object>();
        claims.put("type", "refresh");
        return generateToken(username, appProperties.getSecurity().getRefreshTtlSeconds(), claims);
    }

    /**
     * 创建并返回处理结果。
     *
     * @param username 用户名。
     *
     * @return 字符串结果。
     */
    public String generateChallengeToken(String username) {
        Map<String, Object> claims = new HashMap<String, Object>();
        claims.put("type", "challenge");
        return generateToken(username, appProperties.getSecurity().getChallengeTtlSeconds(), claims);
    }

    /**
     * 校验并处理输入数据。
     *
     * @param token 下载令牌。
     *
     * @return 处理结果对象。
     */
    public Jws<Claims> parse(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getKey())
                .build()
                .parseClaimsJws(token);
    }

    /**
     * 判断当前状态。
     *
     * @param token 下载令牌。
     * @param type 输入参数。
     *
     * @return 处理是否成功。
     */
    public boolean isType(String token, String type) {
        String tokenType = parse(token).getBody().get("type", String.class);
        return type.equals(tokenType);
    }

    // 创建并返回处理结果。
    private String generateToken(String username, long ttlSeconds, Map<String, Object> claims) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(ttlSeconds);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setId(UUID.randomUUID().toString())
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(exp))
                .signWith(getKey())
                .compact();
    }

    // 返回对应数据。
    private SecretKey getKey() {
        byte[] decoded = Base64.getDecoder().decode(appProperties.getSecurity().getJwtSecret().getBytes(StandardCharsets.UTF_8));
        return Keys.hmacShaKeyFor(decoded);
    }
}
