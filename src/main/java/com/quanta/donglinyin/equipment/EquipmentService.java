package com.quanta.donglinyin.equipment;

import com.quanta.donglinyin.auth.CurrentUser;
import com.quanta.donglinyin.borrow.BorrowRequestRepository;
import com.quanta.donglinyin.borrow.BorrowState;
import com.quanta.donglinyin.common.PageResult;
import com.quanta.donglinyin.common.Pagination;
import com.quanta.donglinyin.common.TimeUtils;
import com.quanta.donglinyin.common.error.BusinessException;
import com.quanta.donglinyin.equipment.dto.CreateEquipmentRequest;
import com.quanta.donglinyin.equipment.dto.EquipmentResponse;
import com.quanta.donglinyin.equipment.dto.UpdateEquipmentRequest;
import com.quanta.donglinyin.idempotency.CreationResult;
import com.quanta.donglinyin.idempotency.IdempotencyService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class EquipmentService {
    public static final List<BorrowState> ACTIVE_STATES = List.of(
            BorrowState.PENDING, BorrowState.APPROVED, BorrowState.BORROWED);

    private final EquipmentRepository equipmentRepository;
    private final BorrowRequestRepository borrowRequestRepository;
    private final IdempotencyService idempotencyService;

    public EquipmentService(EquipmentRepository equipmentRepository,
                            BorrowRequestRepository borrowRequestRepository,
                            IdempotencyService idempotencyService) {
        this.equipmentRepository = equipmentRepository;
        this.borrowRequestRepository = borrowRequestRepository;
        this.idempotencyService = idempotencyService;
    }

    @Transactional(readOnly = true)
    public PageResult<EquipmentResponse> list(String keyword, String statusValue, String category,
                                               String startTime, String endTime,
                                               String pageValue, String sizeValue) {
        if (keyword != null && keyword.length() > 64) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "搜索关键词不能超过64字");
        }
        EquipmentStatus status = parseStatus(statusValue);
        Pagination pagination = Pagination.of(pageValue, sizeValue);
        TimeWindow window = timeWindow(startTime, endTime);
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String normalizedCategory = category == null || category.isBlank() ? null : category;
        Page<EquipmentEntity> page = equipmentRepository.search(normalizedKeyword, status, normalizedCategory,
                pagination.toPageRequest());
        List<EquipmentResponse> list = page.getContent().stream()
                .map(equipment -> toResponse(equipment, window.start(), window.end()))
                .toList();
        return new PageResult<>(list, page.getTotalElements(), pagination.page(), pagination.size());
    }

    public CreationResult<EquipmentResponse> create(CurrentUser user, String key, CreateEquipmentRequest request) {
        return idempotencyService.execute(user, key, "POST /api/equipments", request,
                EquipmentResponse.class, () -> createNew(request));
    }

    EquipmentResponse createNew(CreateEquipmentRequest request) {
        EquipmentStatus status = request.status() == null || request.status().isBlank()
                ? EquipmentStatus.AVAILABLE : parseStatus(request.status());
        if (status == EquipmentStatus.RETIRED) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "新增设备不能直接设为已报废");
        }
        String name = request.name().trim();
        String model = request.model().trim();
        if (equipmentRepository.existsByNameAndModel(name, model)) {
            throw BusinessException.conflict("DUPLICATE_EQUIPMENT", "相同名称和型号的设备已存在");
        }
        Instant now = Instant.now();
        EquipmentEntity equipment = new EquipmentEntity(name, model, request.category(), status,
                request.totalQuantity(), request.remark(), now, now);
        equipmentRepository.save(equipment);
        return toResponse(equipment, now, now.plusMillis(1));
    }

    @Transactional
    public EquipmentResponse update(Long id, UpdateEquipmentRequest request) {
        EquipmentEntity equipment = equipmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> BusinessException.notFound("设备不存在"));
        EquipmentStatus nextStatus = request.status() == null ? equipment.getStatus() : parseStatus(request.status());
        if (equipment.getStatus() == EquipmentStatus.RETIRED && nextStatus != EquipmentStatus.RETIRED) {
            throw BusinessException.conflict("INVALID_STATE_TRANSITION", "已报废设备不能恢复状态");
        }
        boolean hasActiveRequests = borrowRequestRepository.existsByEquipmentIdAndStateIn(id, ACTIVE_STATES);
        if (request.totalQuantity() != null && request.totalQuantity() < equipment.getTotalQuantity() && hasActiveRequests) {
            throw BusinessException.conflict("QUANTITY_REDUCTION_NOT_ALLOWED", "存在有效申请时不能减少设备总数");
        }
        if (nextStatus == EquipmentStatus.RETIRED && equipment.getStatus() != EquipmentStatus.RETIRED && hasActiveRequests) {
            throw BusinessException.conflict("ACTIVE_REQUESTS_EXIST", "存在有效申请时不能报废设备");
        }
        String nextName = request.name() == null ? equipment.getName() : request.name().trim();
        String nextModel = request.model() == null ? equipment.getModel() : request.model().trim();
        if (equipmentRepository.existsByNameAndModelAndIdNot(nextName, nextModel, id)) {
            throw BusinessException.conflict("DUPLICATE_EQUIPMENT", "相同名称和型号的设备已存在");
        }
        equipment.setName(nextName);
        equipment.setModel(nextModel);
        if (request.category() != null) equipment.setCategory(request.category());
        if (request.totalQuantity() != null) equipment.setTotalQuantity(request.totalQuantity());
        equipment.setStatus(nextStatus);
        if (request.remark() != null) equipment.setRemark(request.remark());
        equipment.setUpdatedAt(Instant.now());
        Instant now = Instant.now();
        return toResponse(equipment, now, now.plusMillis(1));
    }

    public int availableQuantity(EquipmentEntity equipment, Instant start, Instant end) {
        if (equipment.getStatus() != EquipmentStatus.AVAILABLE) return 0;
        long occupied = borrowRequestRepository.sumOccupiedQuantity(equipment.getId(), ACTIVE_STATES, start, end);
        return Math.max(0, equipment.getTotalQuantity() - Math.toIntExact(occupied));
    }

    public EquipmentResponse toResponse(EquipmentEntity equipment, Instant start, Instant end) {
        return new EquipmentResponse(equipment.getId(), equipment.getName(), equipment.getModel(),
                equipment.getCategory(), equipment.getStatus(), equipment.getTotalQuantity(),
                availableQuantity(equipment, start, end), equipment.getRemark(),
                TimeUtils.iso(equipment.getCreatedAt()), TimeUtils.iso(equipment.getUpdatedAt()));
    }

    private EquipmentStatus parseStatus(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return EquipmentStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "设备状态不合法");
        }
    }

    private TimeWindow timeWindow(String startTime, String endTime) {
        boolean hasStart = startTime != null && !startTime.isBlank();
        boolean hasEnd = endTime != null && !endTime.isBlank();
        if (!hasStart && !hasEnd) {
            Instant now = Instant.now();
            return new TimeWindow(now, now.plusMillis(1));
        }
        if (!hasStart || !hasEnd) {
            throw BusinessException.badRequest("INVALID_TIME_RANGE", "开始时间和结束时间必须成对出现");
        }
        Instant start = TimeUtils.parse(startTime);
        Instant end = TimeUtils.parse(endTime);
        if (!end.isAfter(start)) {
            throw BusinessException.badRequest("INVALID_TIME_RANGE", "结束时间必须晚于开始时间");
        }
        return new TimeWindow(start, end);
    }

    private record TimeWindow(Instant start, Instant end) {
    }
}
