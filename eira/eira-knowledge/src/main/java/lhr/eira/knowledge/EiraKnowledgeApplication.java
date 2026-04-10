package lhr.eira.knowledge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import lhr.eira.infrastructure.config.ai.AiConfig;

/**
 * eira-knowledge 知识库模块启动类
 *
 * 功能：
 * 1. 文档上传与解析
 * 2. RAG 检索问答
 * 3. Query Routing (区分查人/查文档)
 */
@SpringBootApplication
@EnableConfigurationProperties
@ComponentScan(basePackages = {
        "lhr.eira.knowledge",
        "lhr.eira.infrastructure"
})
@Import(AiConfig.class)
public class EiraKnowledgeApplication {

    public static void main(String[] args) {
        SpringApplication.run(EiraKnowledgeApplication.class, args);
    }
}
