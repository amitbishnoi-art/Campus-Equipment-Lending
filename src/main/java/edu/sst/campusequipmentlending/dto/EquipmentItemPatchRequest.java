package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record EquipmentItemPatchRequest(
        String name,
        String description,
        Set<@NotBlank String> tags,
        Long ownerId) {
}
