package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record EquipmentItemReplaceRequest(
        @NotBlank String name,
        @NotBlank String description,
        @NotEmpty Set<@NotBlank String> tags,
        @NotNull Long ownerId) {
}
