package edu.sst.campusequipmentlending.dto;

import java.util.Set;

public record LendingDeskProfileResponse(
        Long id,
        String name,
        String email,
        String summary,
        Set<String> tags) {
}
