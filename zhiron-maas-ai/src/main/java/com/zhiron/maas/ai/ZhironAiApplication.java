package com.zhiron.maas.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan({"com.zhiron.maas.ai.mapper", "com.zhiron.maas.ai.rbac.mapper", "com.zhiron.maas.ai.auth.mapper", "com.zhiron.maas.ai.billing.mapper", "com.zhiron.maas.ai.apikey.mapper", "com.zhiron.maas.ai.wallet.mapper", "com.zhiron.maas.ai.chat.mapper"})
@EnableAsync
@EnableRetry
public class ZhironAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZhironAiApplication.class, args);
    }
}
