package com.research;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.research.mapper")
public class ResearchSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(ResearchSystemApplication.class, args);
    }
}
