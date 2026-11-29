package com.autoinsight;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.autoinsight.**.mapper")
@ConfigurationPropertiesScan
@EnableAsync
public class AutoInsightApplication {
    public static void main(String[] args) {
        SpringApplication.run(AutoInsightApplication.class, args);
    }
}
