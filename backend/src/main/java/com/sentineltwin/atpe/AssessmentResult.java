package com.sentineltwin.atpe;

import com.sentineltwin.enums.ThreatCategory;

import java.util.List;

public record AssessmentResult(
        int score,
        ThreatCategory category,
        List<ScoreFactor> factors,
        String explanation,
        boolean incidentRecommended
) {
}
