package lhr.eira.infrastructure;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import lhr.eira.infrastructure.config.oss.OssProperties;

@SpringBootApplication
@EnableConfigurationProperties(OssProperties.class)
public class EiraInfrastructureApplication {

	public static void main(String[] args) {
		SpringApplication.run(EiraInfrastructureApplication.class, args);
	}

}
