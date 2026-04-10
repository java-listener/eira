package lhr.eira.interview;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import lhr.eira.infrastructure.config.ai.AiConfig;

/**
 * eira-interview 面试模块启动类
 *
 * 功能：
 * 1. 面试题生成
 * 2. AI对话辅助
 * 3. 面试记录
 */
@SpringBootApplication
@EnableConfigurationProperties
@ComponentScan(basePackages = {
        "lhr.eira.interview",
        "lhr.eira.infrastructure"
})
@Import(AiConfig.class)
public class EiraInterviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(EiraInterviewApplication.class, args);
    }
}
