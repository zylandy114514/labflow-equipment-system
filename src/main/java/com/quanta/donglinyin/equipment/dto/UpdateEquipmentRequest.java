package com.quanta.donglinyin.equipment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateEquipmentRequest(
        @Size(min = 1, max = 64, message = "设备名称长度须为1到64字") String name,
        @Size(min = 1, max = 64, message = "设备型号长度须为1到64字") String model,
        @Size(max = 32, message = "设备分类不能超过32字") String category,
        @Min(value = 1, message = "设备总数至少为1") @Max(value = 999, message = "设备总数不能超过999") Integer totalQuantity,
        String status,
        @Size(max = 255, message = "备注不能超过255字") String remark
) {
}
