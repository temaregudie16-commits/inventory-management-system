package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.StorageLocation;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.backend.repository.StorageLocationRepository;
import com.university.inventory.shared.dto.StorageLocationDTO;
import com.university.inventory.shared.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StorageLocationServiceTest {
    @Test
    void createsWarehouseAsRootLocation() {
        StorageLocationRepository locations = mock(StorageLocationRepository.class);
        ItemRepository items = mock(ItemRepository.class);
        when(locations.existsByCodeIgnoreCase("WH-01")).thenReturn(false);
        when(locations.save(any(StorageLocation.class))).thenAnswer(call -> call.getArgument(0));

        StorageLocationService service = new StorageLocationService(locations, items);
        StorageLocationDTO created = service.create(StorageLocationDTO.builder()
                .code("WH-01").name("Main Warehouse").type("WAREHOUSE").build());

        assertEquals("WH-01", created.getCode());
        assertEquals("WAREHOUSE", created.getType());
        assertNull(created.getParentId());
        verify(locations).save(any(StorageLocation.class));
    }

    @Test
    void rejectsRoomWithoutWarehouseParent() {
        StorageLocationRepository locations = mock(StorageLocationRepository.class);
        StorageLocationService service = new StorageLocationService(locations, mock(ItemRepository.class));
        StorageLocationDTO dto = StorageLocationDTO.builder()
                .code("RM-01").name("Room 1").type("ROOM").build();

        assertThrows(ValidationException.class, () -> service.create(dto));
        verify(locations, never()).save(any());
    }

    @Test
    void rejectsParentOfWrongLevel() {
        StorageLocationRepository locations = mock(StorageLocationRepository.class);
        UUID parentId = UUID.randomUUID();
        StorageLocation parent = StorageLocation.builder().id(parentId).type("SHELF").name("Shelf A").active(true).build();
        when(locations.existsByCodeIgnoreCase("BIN-01")).thenReturn(false);
        when(locations.findById(parentId)).thenReturn(Optional.of(parent));
        StorageLocationService service = new StorageLocationService(locations, mock(ItemRepository.class));

        StorageLocationDTO dto = StorageLocationDTO.builder().code("BIN-01").name("Bin 1")
                .type("BIN").parentId(parentId).build();

        assertThrows(ValidationException.class, () -> service.create(dto));
        verify(locations, never()).save(any());
    }
}
