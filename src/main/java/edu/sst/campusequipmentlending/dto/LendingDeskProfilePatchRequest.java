package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record LendingDeskProfilePatchRequest(
        String name,
        @Email String email,
        String summary,
        Set<@NotBlank String> tags) {
}
