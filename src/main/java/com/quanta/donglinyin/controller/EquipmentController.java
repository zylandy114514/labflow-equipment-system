package com.quanta.donglinyin.controller;

import com.quanta.donglinyin.auth.CurrentUser;
import com.quanta.donglinyin.common.ApiResponse;
import com.quanta.donglinyin.common.PageResult;
import com.quanta.donglinyin.equipment.EquipmentService;
import com.quanta.donglinyin.equipment.dto.CreateEquipmentRequest;
import com.quanta.donglinyin.equipment.dto.EquipmentResponse;
import com.quanta.donglinyin.equipment.dto.UpdateEquipmentRequest;
import com.quanta.donglinyin.idempotency.CreationResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equipments")
public class EquipmentController {
    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    public ApiResponse<PageResult<EquipmentResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size) {
        return ApiResponse.ok(equipmentService.list(keyword, status, category, startTime, endTime, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EQUIPMENT_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<EquipmentResponse>> create(
            @AuthenticationPrincipal CurrentUser user,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody CreateEquipmentRequest request) {
        CreationResult<EquipmentResponse> result = equipmentService.create(user, key, request);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(ApiResponse.ok(result.data()));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('EQUIPMENT_ADMIN', 'ADMIN')")
    public ApiResponse<EquipmentResponse> update(@PathVariable Long id,
                                                  @Valid @RequestBody UpdateEquipmentRequest request) {
        return ApiResponse.ok(equipmentService.update(id, request));
    }
}
