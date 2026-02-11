/**
 * 启动类：初始化后端应用配置。
 */
package vpn.mzzcloud.cn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import vpn.mzzcloud.cn.config.AppProperties;

@EnableScheduling
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class Main {

    /**
     * 启动后端应用。
     *
     * @param args 启动参数。
     */
    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }
}
