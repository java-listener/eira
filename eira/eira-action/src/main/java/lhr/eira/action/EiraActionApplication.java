package lhr.eira.action;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import lhr.eira.infrastructure.config.ai.AiConfig;

/**
 * eira-action 执行中心启动类
 *
 * 功能：
 * 1. 意图识别
 * 2. 工具调用（日程安排、邮件发送）
 * 3. Action Agent 决策
 */
@SpringBootApplication
@EnableConfigurationProperties
@ComponentScan(basePackages = {
        "lhr.eira.action",
        "lhr.eira.infrastructure"
})
@Import(AiConfig.class)
public class EiraActionApplication {

    public static void main(String[] args) {
        SpringApplication.run(EiraActionApplication.class, args);
    }
}
