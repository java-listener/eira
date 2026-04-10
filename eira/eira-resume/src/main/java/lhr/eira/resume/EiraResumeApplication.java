package lhr.eira.resume;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import lhr.eira.infrastructure.config.oss.OssProperties;

/**
 * eira-resume 简历模块启动类
 *
 * 功能：
 * 1. 简历文件上传与解析 (PDF/Word)
 * 2. 简历文本向量化存储 (支持语义搜索)
 */
@SpringBootApplication
@ComponentScan(basePackages = {
        "lhr.eira.resume",
        "lhr.eira.infrastructure"
})
@EnableConfigurationProperties(OssProperties.class)
public class EiraResumeApplication {

    public static void main(String[] args) {
        SpringApplication.run(EiraResumeApplication.class, args);
    }
}
