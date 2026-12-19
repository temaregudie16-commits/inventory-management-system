
package com.university.inventory.backend.mapper;

import com.university.inventory.backend.entity.Item;
import com.university.inventory.shared.dto.ItemDTO;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.UUID;

@Mapper(componentModel = "spring", uses = CategoryMapper.class)
public interface ItemMapper {

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "storageLocationId", source = "storageLocation.id")
    @Mapping(target = "storageLocationName", source = "storageLocation.name")
    ItemDTO toDTO(Item entity);

    @Mapping(target = "category", ignore = true)
    @Mapping(target = "storageLocation", ignore = true)
    Item toEntity(ItemDTO dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "storageLocation", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntityFromDTO(
            ItemDTO dto,
            @MappingTarget Item entity
    );
}
