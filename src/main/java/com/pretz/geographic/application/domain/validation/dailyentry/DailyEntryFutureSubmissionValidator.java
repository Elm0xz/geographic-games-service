package com.pretz.geographic.application.domain.validation.dailyentry;

import com.pretz.geographic.application.port.in.dailyentry.AddDailyEntryCommand;

import java.time.Clock;
import java.util.stream.Stream;

import static com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntryFailure.Reason.FUTURE_SUBMISSION_TIMESTAMP;

public class DailyEntryFutureSubmissionValidator implements DailyEntryReferenceValidator {

    private final Clock clock;

    public DailyEntryFutureSubmissionValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public ValidatedCommand validate(ValidatedCommand vc, ReferenceLookups lookups) {
        var command = vc.command();
        if (isSubmittedInFuture(command)) {
            return new ValidatedCommand(command, Stream.concat(vc.rejectionResults().stream(), Stream.of(FUTURE_SUBMISSION_TIMESTAMP)).toList());
        } else return vc;
    }

    private boolean isSubmittedInFuture(AddDailyEntryCommand command) {
        return command.submittedAt().isAfter(clock.instant());
    }
}
