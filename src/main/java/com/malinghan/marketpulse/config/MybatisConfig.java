package com.malinghan.marketpulse.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.malinghan.marketpulse.cache.mapper")
public class MybatisConfig {
}
