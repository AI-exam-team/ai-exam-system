package com.aiexam;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
// 👈 删除了 @Disabled，让它真实运行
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
