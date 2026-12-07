package com.sentineltwin.atpe;

import java.util.List;

public record ScoreFactor(
        String factor,
        String input,
        double weight,
        double normalized,
        double contribution,
        String note
) {
}
