
package com.university.inventory.backend.mapper;

import com.university.inventory.backend.entity.Transaction;
import com.university.inventory.shared.dto.TransactionDTO;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(
        componentModel = "spring",
        uses = {ItemMapper.class, UserMapper.class}
)
public interface TransactionMapper {

    @Mapping(target = "itemId", source = "item.id")
    @Mapping(target = "performedById", source = "performedBy.id")
    @Mapping(target = "approvedById", source = "approvedBy.id")
    TransactionDTO toDTO(Transaction entity);

    @Mapping(target = "item", ignore = true)
    @Mapping(target = "performedBy", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    Transaction toEntity(TransactionDTO dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "item", ignore = true)
    @Mapping(target = "performedBy", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntityFromDTO(
            TransactionDTO dto,
            @MappingTarget Transaction entity
    );
}
