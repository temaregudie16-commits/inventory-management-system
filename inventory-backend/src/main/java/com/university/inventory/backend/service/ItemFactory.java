package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.Category;
import com.university.inventory.backend.entity.Item;
import com.university.inventory.backend.entity.StorageLocation;
import com.university.inventory.backend.mapper.ItemMapper;
import com.university.inventory.shared.dto.ItemDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Factory Method for constructing a fully-associated Item aggregate from an input DTO.
 */
@Component
@RequiredArgsConstructor
public class ItemFactory {
    private final ItemMapper itemMapper;

    public Item create(ItemDTO dto, Category category, StorageLocation storageLocation, String username) {
        Item item = itemMapper.toEntity(dto);
        item.setCategory(category);
        item.setStorageLocation(storageLocation);
        if (storageLocation != null && (item.getLocation() == null || item.getLocation().isBlank())) {
            item.setLocation(storageLocation.getName());
        }
        item.setCreatedBy(username);
        item.setUpdatedBy(username);
        item.computeDerivedFields();
        return item;
    }
}
