package com.sentineltwin;

import com.sentineltwin.config.AtpeProperties;
import com.sentineltwin.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, AtpeProperties.class})
public class SentinelTwinApplication {

    public static void main(String[] args) {
        SpringApplication.run(SentinelTwinApplication.class, args);
    }
}
