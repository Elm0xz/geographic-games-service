package com.pretz.geographic.application.domain.validation.dailyentry;

import com.pretz.geographic.application.domain.service.ValidationIntermediateResult;

import java.util.List;

/**
 * Runs validators in order. Each one sees only the entries passed by its predecessors, so an entry gets a single failure.
 */
public class DailyEntryContextualChainValidator implements DailyEntryContextualValidator {

    private final List<DailyEntryContextualValidator> validators;

    public DailyEntryContextualChainValidator(List<DailyEntryContextualValidator> validators) {
        this.validators = validators;
    }

    @Override
    public ValidationIntermediateResult validate(ValidationIntermediateResult validationIntermediateResult,
                                                 ContextualLookups contextualLookups) {
        var result = validationIntermediateResult;
        for (var validator : validators) {
            result = validator.validate(result, contextualLookups);
        }
        return result;
    }
}
