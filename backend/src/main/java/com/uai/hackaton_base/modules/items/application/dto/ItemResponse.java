package com.uai.hackaton_base.modules.items.application.dto;

import com.uai.hackaton_base.modules.items.domain.Item;

import java.time.Instant;

public record ItemResponse(
        Long id,
        String name,
        String description,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
    public static ItemResponse from(Item item) {
        return new ItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getStatus(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
