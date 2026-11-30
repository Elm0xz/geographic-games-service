package com.pretz.geographic.application.domain.validation.dailyentry;

import com.pretz.geographic.application.domain.model.DailyEntry;
import com.pretz.geographic.application.domain.service.ValidationIntermediateResult;
import com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntryFailure;

import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntryFailure.Reason.PREMATURE_SUBMISSION;

/**
 * Rejects entries submitted before the puzzle for their date was available.
 */
public class DailyEntryResetTimeValidator implements DailyEntryContextualValidator {

    @Override
    public ValidationIntermediateResult validate(ValidationIntermediateResult validationIntermediateResult,
                                                 ContextualLookups contextualLookups) {

        var entriesPartitionedByReset = validationIntermediateResult.entriesPassed().stream()
                .collect(Collectors.partitioningBy(this::isSubmittedBeforeReset));
        var newFailures = entriesPartitionedByReset.get(true).stream()
                .map(it -> AddDailyEntryFailure.of(it, PREMATURE_SUBMISSION));
        return new ValidationIntermediateResult(entriesPartitionedByReset.get(false),
                Stream.concat(validationIntermediateResult.failures().stream(), newFailures).toList());
    }

    private boolean isSubmittedBeforeReset(DailyEntry entry) {
        return entry.submittedAt().isBefore(entry.game().resetAt(entry.date()));
    }
}
