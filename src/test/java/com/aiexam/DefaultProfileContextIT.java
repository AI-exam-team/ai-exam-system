package com.aiexam;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource; // 👈 新增
import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@TestPropertySource(properties = {
    // 👈 给测试环境提供一个足够长的假密钥，防止 JwtService 构造失败
    "app.auth.jwt.secret=A_TEST_SECRET_MUST_BE_AT_LEAST_32_BYTES_LONG_FOR_HMAC_SHA"
}) 
public class DefaultProfileContextIT {
    @Autowired
    private ApplicationContext ctx;

    @Test
    void contextLoadsAndNoDbBeans() {
        DataSource ds = ctx.getBeanProvider(DataSource.class).getIfAvailable();
        EntityManagerFactory emf = ctx.getBeanProvider(EntityManagerFactory.class).getIfAvailable();
        assertNull(ds, "默认 profile 不应存在 DataSource Bean");
        assertNull(emf, "默认 profile 不应存在 EntityManagerFactory Bean");
    }
}
