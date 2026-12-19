package com.university.inventory.shared.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StorageLocationDTO {
    private UUID id;
    @NotBlank @Size(max = 40)
    private String code;
    @NotBlank @Size(max = 120)
    private String name;
    @NotBlank
    private String type;
    private UUID parentId;
    private String parentName;
    @Size(max = 500)
    private String description;
    private Boolean active;
}
