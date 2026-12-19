package com.quanta.donglinyin.borrow;

import com.quanta.donglinyin.auth.CurrentUser;
import com.quanta.donglinyin.borrow.dto.BorrowResponse;
import com.quanta.donglinyin.borrow.dto.CreateBorrowRequest;
import com.quanta.donglinyin.borrow.dto.ReviewRequest;
import com.quanta.donglinyin.common.ApiResponse;
import com.quanta.donglinyin.common.PageResult;
import com.quanta.donglinyin.idempotency.CreationResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/borrow-requests")
public class BorrowController {
    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BorrowResponse>> create(
            @AuthenticationPrincipal CurrentUser user,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody CreateBorrowRequest request) {
        CreationResult<BorrowResponse> result = borrowService.create(user, key, request);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(ApiResponse.ok(result.data()));
    }

    @GetMapping("/me")
    public ApiResponse<PageResult<BorrowResponse>> mine(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size) {
        return ApiResponse.ok(borrowService.mine(user, state, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<BorrowResponse> detail(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(borrowService.detail(user, id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EQUIPMENT_ADMIN', 'ADMIN')")
    public ApiResponse<PageResult<BorrowResponse>> list(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size) {
        return ApiResponse.ok(borrowService.list(state, equipmentId, userId, page, size));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<BorrowResponse> cancel(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return ApiResponse.ok(borrowService.cancel(user, id));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('EQUIPMENT_ADMIN', 'ADMIN')")
    public ApiResponse<BorrowResponse> review(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                               @Valid @RequestBody ReviewRequest request) {
        return ApiResponse.ok(borrowService.review(user, id, request));
    }

    @PostMapping("/{id}/pickup")
    @PreAuthorize("hasAnyRole('EQUIPMENT_ADMIN', 'ADMIN')")
    public ApiResponse<BorrowResponse> pickup(@PathVariable Long id) {
        return ApiResponse.ok(borrowService.pickup(id));
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('EQUIPMENT_ADMIN', 'ADMIN')")
    public ApiResponse<BorrowResponse> returnEquipment(@PathVariable Long id) {
        return ApiResponse.ok(borrowService.returnEquipment(id));
    }
}
