package com.pretz.geographic.infrastructure.configuration;

import com.pretz.geographic.application.domain.service.BaseWeeklyRankingCalculator;
import com.pretz.geographic.application.domain.service.DailyEntriesService;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryContextualChainValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryContextualValidationManager;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryContextualValidator;
import com.pretz.geographic.application.domain.service.DailyEntryDuplicatesResolver;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryReferenceChainValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryReferenceValidationManager;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryReferenceValidator;
import com.pretz.geographic.application.domain.service.DailyRankingService;
import com.pretz.geographic.application.domain.service.GameService;
import com.pretz.geographic.application.domain.service.PlayerService;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryFutureSubmissionValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryGameValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryInactiveGameValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryPlayerValidator;
import com.pretz.geographic.application.domain.service.WeeklyRankingCalculator;
import com.pretz.geographic.application.domain.service.WeeklyRankingService;
import com.pretz.geographic.application.domain.validation.DailyRankingDateValidator;
import com.pretz.geographic.application.domain.validation.RankingCalendar;
import com.pretz.geographic.application.domain.validation.WeekValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryResetTimeValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryWeekClosureValidator;
import com.pretz.geographic.application.port.in.GetDailyRankingUseCase;
import com.pretz.geographic.application.port.in.GetWeeklyRankingUseCase;
import com.pretz.geographic.application.port.in.dailyentry.AddDailyEntriesUseCase;
import com.pretz.geographic.application.port.out.LoadDailyEntriesPort;
import com.pretz.geographic.application.port.out.LoadGamePort;
import com.pretz.geographic.application.port.out.LoadPlayerPort;
import com.pretz.geographic.application.port.out.LoadWeeklyRankingPort;
import com.pretz.geographic.application.port.out.SaveDailyEntryPort;
import com.pretz.geographic.application.port.out.SaveGamePort;
import com.pretz.geographic.application.port.out.SavePlayerPort;
import com.pretz.geographic.application.port.out.SaveWeeklyRankingPort;
import com.pretz.geographic.application.port.out.UpdateGameStatePort;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.util.List;

@Configuration
@EnableConfigurationProperties(RankingProperties.class)
public class GeographicGamesConfig {

    @Bean
    AddDailyEntriesUseCase addDailyEntriesUseCase(SaveDailyEntryPort saveDailyEntryPort,
                                                  DailyEntryReferenceValidationManager dailyEntryReferenceValidationManager,
                                                  DailyEntryContextualValidationManager dailyEntryContextualValidationManager,
                                                  DailyEntryDuplicatesResolver dailyEntryDuplicatesResolver) {
        return new DailyEntriesService(
                saveDailyEntryPort,
                dailyEntryReferenceValidationManager,
                dailyEntryContextualValidationManager,
                dailyEntryDuplicatesResolver);
    }

    @Bean
    GetDailyRankingUseCase getDailyRankingUseCase(LoadGamePort loadGamePort,
                                                  LoadDailyEntriesPort loadDailyEntriesPort,
                                                  DailyRankingDateValidator dailyRankingDateValidator) {
        return new DailyRankingService(
                loadGamePort,
                loadDailyEntriesPort,
                dailyRankingDateValidator);
    }

    @Bean
    GetWeeklyRankingUseCase getWeeklyRankingUseCase(LoadWeeklyRankingPort loadWeeklyRankingPort,
                                                    SaveWeeklyRankingPort saveWeeklyRankingPort,
                                                    LoadGamePort loadGamePort,
                                                    WeekValidator weekValidator,
                                                    WeeklyRankingCalculator weeklyRankingCalculator,
                                                    GetDailyRankingUseCase getDailyRankingUseCase) {
        return new WeeklyRankingService(
                loadWeeklyRankingPort,
                saveWeeklyRankingPort,
                loadGamePort,
                weekValidator,
                weeklyRankingCalculator,
                getDailyRankingUseCase);
    }

    @Bean
    GameService gameService(LoadGamePort loadGamePort,
                            SaveGamePort saveGamePort,
                            UpdateGameStatePort updateGameStatePort,
                            LoadDailyEntriesPort loadDailyEntriesPort,
                            LoadWeeklyRankingPort loadWeeklyRankingPort,
                            RankingProperties rankingProperties) {
        return new GameService(loadGamePort, saveGamePort, updateGameStatePort, loadDailyEntriesPort,
                loadWeeklyRankingPort, rankingProperties.timezone());
    }

    @Bean
    PlayerService playerService(LoadPlayerPort loadPlayerPort, SavePlayerPort savePlayerPort) {
        return new PlayerService(loadPlayerPort, savePlayerPort);
    }

    @Bean
    Clock rankingClock(RankingProperties rankingProperties) {
        return Clock.system(rankingProperties.timezone());
    }

    @Bean
    RankingCalendar rankingCalendar(Clock clock, RankingProperties rankingProperties) {
        return new RankingCalendar(clock, rankingProperties.offset());
    }

    @Bean
    DailyRankingDateValidator dailyRankingDateValidator(RankingCalendar rankingCalendar) {
        return new DailyRankingDateValidator(rankingCalendar);
    }

    @Bean
    WeekValidator weekValidator(RankingCalendar rankingCalendar) {
        return new WeekValidator(rankingCalendar);
    }

    @Bean
    WeeklyRankingCalculator weeklyRankingCalculator() {
        return new BaseWeeklyRankingCalculator();
    }

    @Bean
    DailyEntryReferenceValidationManager dailyEntryReferenceValidatorWrapper(LoadGamePort loadGamePort,
                                                                             LoadPlayerPort loadPlayerPort,
                                                                             DailyEntryReferenceValidator validator) {
        return new DailyEntryReferenceValidationManager(loadGamePort, loadPlayerPort, validator);
    }

    @Bean
    @Primary
    DailyEntryReferenceValidator dailyEntryReferenceValidator(DailyEntryFutureSubmissionValidator dailyEntryFutureSubmissionValidator,
                                                              DailyEntryGameValidator dailyEntryGameValidator,
                                                              DailyEntryInactiveGameValidator dailyEntryInactiveGameValidator,
                                                              DailyEntryPlayerValidator dailyEntryPlayerValidator) {
        return new DailyEntryReferenceChainValidator(List.of(dailyEntryFutureSubmissionValidator,
                dailyEntryGameValidator, dailyEntryInactiveGameValidator, dailyEntryPlayerValidator));
    }

    @Bean
    DailyEntryFutureSubmissionValidator futureSubmissionValidator(Clock clock) {
        return new DailyEntryFutureSubmissionValidator(clock);
    }

    @Bean
    DailyEntryGameValidator gameValidator() {
        return new DailyEntryGameValidator();
    }

    @Bean
    DailyEntryInactiveGameValidator inactiveGameValidator() {
        return new DailyEntryInactiveGameValidator();
    }

    @Bean
    DailyEntryPlayerValidator playerValidator() {
        return new DailyEntryPlayerValidator();
    }

    @Bean
    DailyEntryContextualValidationManager dailyEntryContextualValidator(LoadWeeklyRankingPort loadWeeklyRankingPort,
                                                                        DailyEntryContextualValidator validator) {
        return new DailyEntryContextualValidationManager(loadWeeklyRankingPort, validator);
    }

    @Bean
    @Primary
    DailyEntryContextualValidator dailyEntryContextualChainValidator(DailyEntryResetTimeValidator dailyEntryResetTimeValidator,
                                                                     DailyEntryWeekClosureValidator dailyEntryWeekClosureValidator) {
        return new DailyEntryContextualChainValidator(List.of(dailyEntryResetTimeValidator, dailyEntryWeekClosureValidator));
    }

    @Bean
    DailyEntryResetTimeValidator dailyEntryResetTimeValidator() {
        return new DailyEntryResetTimeValidator();
    }

    @Bean
    DailyEntryWeekClosureValidator dailyEntryWeekClosureValidator() {
        return new DailyEntryWeekClosureValidator();
    }

    @Bean
    DailyEntryDuplicatesResolver dailyEntryDuplicatesResolver(LoadDailyEntriesPort loadDailyEntriesPort) {
        return new DailyEntryDuplicatesResolver(loadDailyEntriesPort);
    }
}
