package com.quanta.donglinyin.equipment;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<EquipmentEntity, Long> {
    boolean existsByNameAndModel(String name, String model);
    boolean existsByNameAndModelAndIdNot(String name, String model, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from EquipmentEntity e where e.id = :id")
    Optional<EquipmentEntity> findByIdForUpdate(@Param("id") Long id);

    @Query(value = "select e from EquipmentEntity e where " +
            "(:keyword is null or lower(e.name) like lower(concat('%', :keyword, '%')) " +
            "or lower(e.model) like lower(concat('%', :keyword, '%'))) " +
            "and (:status is null or e.status = :status) " +
            "and (:category is null or e.category = :category) order by e.id asc",
            countQuery = "select count(e) from EquipmentEntity e where " +
                    "(:keyword is null or lower(e.name) like lower(concat('%', :keyword, '%')) " +
                    "or lower(e.model) like lower(concat('%', :keyword, '%'))) " +
                    "and (:status is null or e.status = :status) " +
                    "and (:category is null or e.category = :category)")
    Page<EquipmentEntity> search(@Param("keyword") String keyword,
                                 @Param("status") EquipmentStatus status,
                                 @Param("category") String category,
                                 Pageable pageable);
}
