package com.quanta.donglinyin.borrow;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

public interface BorrowRequestRepository extends JpaRepository<BorrowRequestEntity, Long> {
    @Query("select coalesce(sum(b.quantity), 0) from BorrowRequestEntity b " +
            "where b.equipment.id = :equipmentId and b.state in :states " +
            "and b.startTime < :endTime and b.endTime > :startTime")
    Long sumOccupiedQuantity(@Param("equipmentId") Long equipmentId,
                             @Param("states") Collection<BorrowState> states,
                             @Param("startTime") Instant startTime,
                             @Param("endTime") Instant endTime);

    boolean existsByEquipmentIdAndStateIn(Long equipmentId, Collection<BorrowState> states);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BorrowRequestEntity b where b.id = :id")
    Optional<BorrowRequestEntity> findByIdForUpdate(@Param("id") Long id);

    @Query(value = "select b from BorrowRequestEntity b where b.user.id = :userId " +
            "and (:state is null or b.state = :state) order by b.createdAt desc, b.id desc",
            countQuery = "select count(b) from BorrowRequestEntity b where b.user.id = :userId " +
                    "and (:state is null or b.state = :state)")
    Page<BorrowRequestEntity> findMine(@Param("userId") Long userId,
                                       @Param("state") BorrowState state,
                                       Pageable pageable);

    @Query(value = "select b from BorrowRequestEntity b where (:state is null or b.state = :state) " +
            "and (:equipmentId is null or b.equipment.id = :equipmentId) " +
            "and (:userId is null or b.user.id = :userId) order by b.createdAt desc, b.id desc",
            countQuery = "select count(b) from BorrowRequestEntity b where (:state is null or b.state = :state) " +
                    "and (:equipmentId is null or b.equipment.id = :equipmentId) " +
                    "and (:userId is null or b.user.id = :userId)")
    Page<BorrowRequestEntity> search(@Param("state") BorrowState state,
                                     @Param("equipmentId") Long equipmentId,
                                     @Param("userId") Long userId,
                                     Pageable pageable);
}
