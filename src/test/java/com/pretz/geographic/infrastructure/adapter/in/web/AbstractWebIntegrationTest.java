package com.pretz.geographic.infrastructure.adapter.in.web;

import com.pretz.geographic.TestTime;
import com.pretz.geographic.infrastructure.adapter.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;

@SpringBootTest(properties = {"geographic.ranking.timezone=Europe/Warsaw", "geographic.ranking.offset=8h"})
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AbstractWebIntegrationTest.FixedClockConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class AbstractWebIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterAll
    void truncateAll() {
        jdbcTemplate.execute(TRUNCATE_ALL);
    }

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return TestTime.CLOCK;
        }
    }
}
