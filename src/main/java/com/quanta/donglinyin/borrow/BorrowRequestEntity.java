package com.quanta.donglinyin.borrow;

import com.quanta.donglinyin.auth.UserEntity;
import com.quanta.donglinyin.equipment.EquipmentEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "borrow_requests")
public class BorrowRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private EquipmentEntity equipment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private Instant startTime;

    @Column(nullable = false)
    private Instant endTime;

    @Column(nullable = false, length = 200)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BorrowState state;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id")
    private UserEntity reviewer;

    private Instant reviewTime;

    @Column(length = 200)
    private String rejectReason;

    private Instant pickupTime;
    private Instant returnTime;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected BorrowRequestEntity() {
    }

    public BorrowRequestEntity(EquipmentEntity equipment, UserEntity user, Integer quantity,
                               Instant startTime, Instant endTime, String purpose, Instant now) {
        this.equipment = equipment;
        this.user = user;
        this.quantity = quantity;
        this.startTime = startTime;
        this.endTime = endTime;
        this.purpose = purpose;
        this.state = BorrowState.PENDING;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public EquipmentEntity getEquipment() { return equipment; }
    public UserEntity getUser() { return user; }
    public Integer getQuantity() { return quantity; }
    public Instant getStartTime() { return startTime; }
    public Instant getEndTime() { return endTime; }
    public String getPurpose() { return purpose; }
    public BorrowState getState() { return state; }
    public UserEntity getReviewer() { return reviewer; }
    public Instant getReviewTime() { return reviewTime; }
    public String getRejectReason() { return rejectReason; }
    public Instant getPickupTime() { return pickupTime; }
    public Instant getReturnTime() { return returnTime; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setState(BorrowState state) { this.state = state; }
    public void setReviewer(UserEntity reviewer) { this.reviewer = reviewer; }
    public void setReviewTime(Instant reviewTime) { this.reviewTime = reviewTime; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public void setPickupTime(Instant pickupTime) { this.pickupTime = pickupTime; }
    public void setReturnTime(Instant returnTime) { this.returnTime = returnTime; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
