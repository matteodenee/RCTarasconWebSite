package fr.rctarascon.platform.shared.web;

import java.net.URI;
import java.time.Instant;

public record ApiProblem(
        URI type,
        String title,
        int status,
        String detail,
        URI instance,
        Instant timestamp) {
}
