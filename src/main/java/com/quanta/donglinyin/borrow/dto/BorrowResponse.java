package com.quanta.donglinyin.borrow.dto;

import com.quanta.donglinyin.borrow.BorrowState;

public record BorrowResponse(
        Long id,
        Long equipmentId,
        String equipmentName,
        String equipmentModel,
        Long userId,
        String username,
        int quantity,
        String startTime,
        String endTime,
        String purpose,
        BorrowState state,
        Long reviewerId,
        String reviewerName,
        String reviewTime,
        String rejectReason,
        String pickupTime,
        String returnTime,
        boolean overdue,
        int overdueDays,
        String createdAt,
        String updatedAt
) {
}
