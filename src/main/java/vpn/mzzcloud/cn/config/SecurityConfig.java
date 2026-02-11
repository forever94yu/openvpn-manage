/**
 * 配置类：负责系统配置与初始化。
 */
package vpn.mzzcloud.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import vpn.mzzcloud.cn.security.InternalTaskAuthenticationFilter;
import vpn.mzzcloud.cn.security.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    // 过滤组件：拦截并处理请求链路。
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final InternalTaskAuthenticationFilter internalTaskAuthenticationFilter;
    // 服务组件：负责业务能力编排。
    private final UserDetailsService userDetailsService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param jwtAuthenticationFilter 输入参数。
     * @param userDetailsService 输入参数。
     */
    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            InternalTaskAuthenticationFilter internalTaskAuthenticationFilter,
            UserDetailsService userDetailsService
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.internalTaskAuthenticationFilter = internalTaskAuthenticationFilter;
        this.userDetailsService = userDetailsService;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param http 输入参数。
     *
     * @return 处理结果对象。
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf().disable()
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeRequests()
                        .antMatchers(
                                "/api/auth/**",
                                "/api/download/**",
                                "/actuator/health",
                                "/swagger-ui/**",
                                "/v3/api-docs/**")
                        .permitAll()
                        .anyRequest().authenticated()
                .and()
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(internalTaskAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * 处理当前业务逻辑。
     *
     * @return 处理结果对象。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder();
    }

    /**
     * 处理当前业务逻辑。
     *
     * @return 处理结果对象。
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param config 配置对象。
     *
     * @return 处理结果对象。
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
