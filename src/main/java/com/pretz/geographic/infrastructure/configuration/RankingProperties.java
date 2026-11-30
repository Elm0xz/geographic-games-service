package com.pretz.geographic.infrastructure.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.time.ZoneId;

/**
 * @param timezone zone in which ranking dates are evaluated
 * @param offset   time after midnight at which results of the previous day are assumed to be ready
 */
@ConfigurationProperties("geographic.ranking")
public record RankingProperties(@DefaultValue("Europe/Warsaw") ZoneId timezone,
                                @DefaultValue("8h") Duration offset) {
}
