package com.quanta.donglinyin.equipment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEquipmentRequest(
        @NotBlank(message = "设备名称不能为空") @Size(max = 64, message = "设备名称不能超过64字") String name,
        @NotBlank(message = "设备型号不能为空") @Size(max = 64, message = "设备型号不能超过64字") String model,
        @Size(max = 32, message = "设备分类不能超过32字") String category,
        @NotNull(message = "设备总数不能为空") @Min(value = 1, message = "设备总数至少为1")
        @Max(value = 999, message = "设备总数不能超过999") Integer totalQuantity,
        String status,
        @Size(max = 255, message = "备注不能超过255字") String remark
) {
}
