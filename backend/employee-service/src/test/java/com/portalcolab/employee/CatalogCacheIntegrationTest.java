package com.portalcolab.employee;

import com.portalcolab.employee.service.DepartmentService;
import com.portalcolab.employee.service.PositionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="portal.catalog-cache.enabled=true")
@Testcontainers
class CatalogCacheIntegrationTest {
    @Container static final PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:17");
    @Container static final GenericContainer<?> redis=new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",postgres::getJdbcUrl);
        registry.add("spring.datasource.username",postgres::getUsername);
        registry.add("spring.datasource.password",postgres::getPassword);
        registry.add("spring.data.redis.host",redis::getHost);
        registry.add("spring.data.redis.port",()->redis.getMappedPort(6379));
    }
    @Autowired DepartmentService departments;
    @Autowired PositionService positions;
    @Autowired StringRedisTemplate cache;

    @Test void departmentWritesInvalidateCachedListAfterCommit() {
        String key="portal:employee:catalog:v1:departments";
        assertTrue(departments.list().isEmpty());
        assertTrue(Boolean.TRUE.equals(cache.hasKey(key)));
        var item=departments.create("Engineering");
        assertFalse(Boolean.TRUE.equals(cache.hasKey(key)));
        assertEquals("Engineering",departments.list().getFirst().name());
        assertTrue(cache.getExpire(key)>0);
        departments.rename(item.getId(),"Platform");
        assertFalse(Boolean.TRUE.equals(cache.hasKey(key)));
        assertEquals("Platform",departments.list().getFirst().name());
        departments.deactivate(item.getId());
        assertFalse(Boolean.TRUE.equals(cache.hasKey(key)));
        assertFalse(departments.list().getFirst().active());
    }

    @Test void positionCacheIsIndependentAndInvalidatedOnMutation() {
        String key="portal:employee:catalog:v1:positions";
        assertTrue(positions.list().isEmpty());
        assertTrue(Boolean.TRUE.equals(cache.hasKey(key)));
        var position=positions.create("Developer");
        assertFalse(Boolean.TRUE.equals(cache.hasKey(key)));
        assertEquals("Developer",positions.list().getFirst().name());
        positions.deactivate(position.getId());
        assertFalse(Boolean.TRUE.equals(cache.hasKey(key)));
        assertFalse(positions.list().getFirst().active());
    }
}
