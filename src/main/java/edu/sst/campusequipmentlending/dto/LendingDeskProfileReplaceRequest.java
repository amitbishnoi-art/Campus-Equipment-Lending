package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

public record LendingDeskProfileReplaceRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        @NotBlank String summary,
        @NotEmpty Set<@NotBlank String> tags) {
}
