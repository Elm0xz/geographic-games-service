package com.pretz.geographic.application.domain.validation.dailyentry;

import java.util.stream.Stream;

import static com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntryFailure.Reason.INACTIVE_GAME;

public class DailyEntryInactiveGameValidator implements DailyEntryReferenceValidator {

    @Override
    public ValidatedCommand validate(ValidatedCommand vc, ReferenceLookups lookups) {
        var game = lookups.games().get(vc.command().game().id());
        if (game != null && !game.active()) {
            return new ValidatedCommand(vc.command(), Stream.concat(vc.rejectionResults().stream(), Stream.of(INACTIVE_GAME)).toList());
        } else return vc;
    }
}
