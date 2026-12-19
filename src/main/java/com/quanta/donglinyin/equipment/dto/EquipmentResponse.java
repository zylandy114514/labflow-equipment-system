package com.quanta.donglinyin.equipment.dto;

import com.quanta.donglinyin.equipment.EquipmentStatus;

public record EquipmentResponse(
        Long id,
        String name,
        String model,
        String category,
        EquipmentStatus status,
        int totalQuantity,
        int availableQuantity,
        String remark,
        String createdAt,
        String updatedAt
) {
}
