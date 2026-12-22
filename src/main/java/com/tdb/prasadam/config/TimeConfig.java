package com.tdb.prasadam.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class TimeConfig {

    /** The only source of "now". Its zone is the business zone, so LocalDate.now(clock) is the IST date. */
    @Bean
    public Clock clock(@Value("${app.business-zone}") ZoneId businessZone) {
        return Clock.system(businessZone);
    }
}
