package com.quanta.donglinyin.borrow;

import com.quanta.donglinyin.auth.CurrentUser;
import com.quanta.donglinyin.auth.UserEntity;
import com.quanta.donglinyin.auth.UserRepository;
import com.quanta.donglinyin.borrow.dto.BorrowResponse;
import com.quanta.donglinyin.borrow.dto.CreateBorrowRequest;
import com.quanta.donglinyin.borrow.dto.ReviewRequest;
import com.quanta.donglinyin.common.PageResult;
import com.quanta.donglinyin.common.Pagination;
import com.quanta.donglinyin.common.TimeUtils;
import com.quanta.donglinyin.common.error.BusinessException;
import com.quanta.donglinyin.equipment.EquipmentEntity;
import com.quanta.donglinyin.equipment.EquipmentRepository;
import com.quanta.donglinyin.equipment.EquipmentService;
import com.quanta.donglinyin.equipment.EquipmentStatus;
import com.quanta.donglinyin.idempotency.CreationResult;
import com.quanta.donglinyin.idempotency.IdempotencyService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class BorrowService {
    private final BorrowRequestRepository borrowRepository;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final EquipmentService equipmentService;
    private final IdempotencyService idempotencyService;

    public BorrowService(BorrowRequestRepository borrowRepository, EquipmentRepository equipmentRepository,
                         UserRepository userRepository, EquipmentService equipmentService,
                         IdempotencyService idempotencyService) {
        this.borrowRepository = borrowRepository;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.equipmentService = equipmentService;
        this.idempotencyService = idempotencyService;
    }

    public CreationResult<BorrowResponse> create(CurrentUser user, String key, CreateBorrowRequest request) {
        return idempotencyService.execute(user, key, "POST /api/borrow-requests", request,
                BorrowResponse.class, () -> createNew(user, request));
    }

    BorrowResponse createNew(CurrentUser user, CreateBorrowRequest request) {
        Instant start = request.startTime().toInstant();
        Instant end = request.endTime().toInstant();
        validateTimeRange(start, end);
        EquipmentEntity equipment = equipmentRepository.findByIdForUpdate(request.equipmentId())
                .orElseThrow(() -> BusinessException.notFound("设备不存在"));
        int quantity = request.quantity() == null ? 1 : request.quantity();
        if (quantity > equipment.getTotalQuantity()) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "借用数量不能超过设备总数");
        }
        if (equipment.getStatus() != EquipmentStatus.AVAILABLE) {
            throw BusinessException.conflict("EQUIPMENT_UNAVAILABLE", "设备维修中或已报废，暂不可申请");
        }
        int available = equipmentService.availableQuantity(equipment, start, end);
        if (available < quantity) {
            throw BusinessException.conflict("INSUFFICIENT_AVAILABILITY",
                    "该时段可用数量为 " + available + "，本次申请 " + quantity + " 台");
        }
        UserEntity applicant = userRepository.getReferenceById(user.id());
        BorrowRequestEntity entity = new BorrowRequestEntity(equipment, applicant, quantity, start, end,
                request.purpose().trim(), Instant.now());
        borrowRepository.save(entity);
        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public PageResult<BorrowResponse> mine(CurrentUser user, String stateValue, String pageValue, String sizeValue) {
        BorrowState state = parseState(stateValue);
        Pagination pagination = Pagination.of(pageValue, sizeValue);
        Page<BorrowRequestEntity> page = borrowRepository.findMine(user.id(), state, pagination.toPageRequest());
        return new PageResult<>(page.getContent().stream().map(this::toResponse).toList(),
                page.getTotalElements(), pagination.page(), pagination.size());
    }

    @Transactional(readOnly = true)
    public PageResult<BorrowResponse> list(String stateValue, Long equipmentId, Long userId,
                                           String pageValue, String sizeValue) {
        BorrowState state = parseState(stateValue);
        Pagination pagination = Pagination.of(pageValue, sizeValue);
        Page<BorrowRequestEntity> page = borrowRepository.search(state, equipmentId, userId, pagination.toPageRequest());
        return new PageResult<>(page.getContent().stream().map(this::toResponse).toList(),
                page.getTotalElements(), pagination.page(), pagination.size());
    }

    @Transactional(readOnly = true)
    public BorrowResponse detail(CurrentUser user, Long id) {
        BorrowRequestEntity entity = borrowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("借用申请不存在"));
        checkOwner(user, entity);
        return toResponse(entity);
    }

    @Transactional
    public BorrowResponse cancel(CurrentUser user, Long id) {
        BorrowRequestEntity entity = lockedRequest(id);
        checkOwner(user, entity);
        if (entity.getState() != BorrowState.PENDING && entity.getState() != BorrowState.APPROVED) {
            throw invalidState("只有待审批或已通过申请可以取消");
        }
        entity.setState(BorrowState.CANCELLED);
        entity.setUpdatedAt(Instant.now());
        return toResponse(entity);
    }

    @Transactional
    public BorrowResponse review(CurrentUser user, Long id, ReviewRequest request) {
        BorrowRequestEntity entity = lockedRequest(id);
        if (entity.getUser().getId().equals(user.id())) {
            throw BusinessException.forbidden("SELF_APPROVAL_FORBIDDEN", "不能审批本人提交的申请");
        }
        if (entity.getState() != BorrowState.PENDING) {
            throw invalidState("只有待审批申请可以审批");
        }
        BorrowState decision;
        try {
            decision = BorrowState.valueOf(request.decision());
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "审批决定只能为 APPROVED 或 REJECTED");
        }
        if (decision != BorrowState.APPROVED && decision != BorrowState.REJECTED) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "审批决定只能为 APPROVED 或 REJECTED");
        }
        if (decision == BorrowState.REJECTED && (request.reason() == null || request.reason().isBlank())) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "驳回申请时必须填写理由");
        }
        entity.setState(decision);
        entity.setReviewer(userRepository.getReferenceById(user.id()));
        entity.setReviewTime(Instant.now());
        entity.setRejectReason(decision == BorrowState.REJECTED ? request.reason().trim() : null);
        entity.setUpdatedAt(Instant.now());
        return toResponse(entity);
    }

    @Transactional
    public BorrowResponse pickup(Long id) {
        BorrowRequestEntity entity = lockedRequest(id);
        if (entity.getState() != BorrowState.APPROVED) {
            throw invalidState("只有已通过申请可以领取");
        }
        entity.setState(BorrowState.BORROWED);
        entity.setPickupTime(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return toResponse(entity);
    }

    @Transactional
    public BorrowResponse returnEquipment(Long id) {
        BorrowRequestEntity entity = lockedRequest(id);
        if (entity.getState() != BorrowState.BORROWED) {
            throw invalidState("只有借用中申请可以归还");
        }
        entity.setState(BorrowState.RETURNED);
        entity.setReturnTime(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return toResponse(entity);
    }

    private BorrowRequestEntity lockedRequest(Long id) {
        return borrowRepository.findByIdForUpdate(id)
                .orElseThrow(() -> BusinessException.notFound("借用申请不存在"));
    }

    private void checkOwner(CurrentUser user, BorrowRequestEntity entity) {
        if (!user.role().canManageEquipment() && !entity.getUser().getId().equals(user.id())) {
            throw BusinessException.forbidden("NOT_OWNER", "不能查看或操作他人的申请");
        }
    }

    private BorrowState parseState(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return BorrowState.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "申请状态不合法");
        }
    }

    private void validateTimeRange(Instant start, Instant end) {
        if (!end.isAfter(start)) {
            throw BusinessException.badRequest("INVALID_TIME_RANGE", "结束时间必须晚于开始时间");
        }
        if (start.isBefore(Instant.now().minus(Duration.ofMinutes(5)))) {
            throw BusinessException.badRequest("INVALID_TIME_RANGE", "开始时间不能早于当前时间5分钟以上");
        }
        if (Duration.between(start, end).compareTo(Duration.ofDays(7)) > 0) {
            throw BusinessException.badRequest("INVALID_TIME_RANGE", "单次借用时长不能超过7天");
        }
    }

    private BusinessException invalidState(String message) {
        return BusinessException.conflict("INVALID_STATE_TRANSITION", message);
    }

    private BorrowResponse toResponse(BorrowRequestEntity entity) {
        Instant now = Instant.now();
        Instant reference = entity.getState() == BorrowState.RETURNED ? entity.getReturnTime() : now;
        boolean overdue = (entity.getState() == BorrowState.BORROWED || entity.getState() == BorrowState.RETURNED)
                && reference != null && reference.isAfter(entity.getEndTime());
        long overdueMillis = overdue ? Duration.between(entity.getEndTime(), reference).toMillis() : 0;
        int overdueDays = overdueMillis > 0 ? Math.toIntExact((overdueMillis + 86_399_999) / 86_400_000) : 0;
        UserEntity reviewer = entity.getReviewer();
        return new BorrowResponse(entity.getId(), entity.getEquipment().getId(), entity.getEquipment().getName(),
                entity.getEquipment().getModel(), entity.getUser().getId(), entity.getUser().getUsername(),
                entity.getQuantity(), TimeUtils.iso(entity.getStartTime()), TimeUtils.iso(entity.getEndTime()),
                entity.getPurpose(), entity.getState(), reviewer == null ? null : reviewer.getId(),
                reviewer == null ? null : reviewer.getUsername(), TimeUtils.iso(entity.getReviewTime()),
                entity.getRejectReason(), TimeUtils.iso(entity.getPickupTime()), TimeUtils.iso(entity.getReturnTime()),
                overdue, overdueDays, TimeUtils.iso(entity.getCreatedAt()), TimeUtils.iso(entity.getUpdatedAt()));
    }
}
