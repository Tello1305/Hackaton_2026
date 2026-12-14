package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.ClientReview;
import com.uai.hackaton_base.modules.requirements.domain.ReviewDecision;
import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;

import java.time.Instant;

/** Una conformidad o una devolución del cliente, con quién la dio y cuándo. */
public record ReviewResponse(Long id, ReviewDecision decision, String comment, PersonSummary author, Instant createdAt) {

    public static ReviewResponse from(ClientReview review) {
        return new ReviewResponse(review.getId(), review.getDecision(), review.getComment(),
                PersonSummary.from(review.getAuthor()), review.getCreatedAt());
    }
}
