package com.quanta.donglinyin.equipment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "equipments", uniqueConstraints =
        @UniqueConstraint(name = "uk_equipment_name_model", columnNames = {"name", "model"}))
public class EquipmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(nullable = false, length = 64)
    private String model;

    @Column(length = 32)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EquipmentStatus status;

    @Column(nullable = false)
    private Integer totalQuantity;

    @Column(length = 255)
    private String remark;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected EquipmentEntity() {
    }

    public EquipmentEntity(String name, String model, String category, EquipmentStatus status,
                           Integer totalQuantity, String remark, Instant createdAt, Instant updatedAt) {
        this.name = name;
        this.model = model;
        this.category = category;
        this.status = status;
        this.totalQuantity = totalQuantity;
        this.remark = remark;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getModel() { return model; }
    public String getCategory() { return category; }
    public EquipmentStatus getStatus() { return status; }
    public Integer getTotalQuantity() { return totalQuantity; }
    public String getRemark() { return remark; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setName(String name) { this.name = name; }
    public void setModel(String model) { this.model = model; }
    public void setCategory(String category) { this.category = category; }
    public void setStatus(EquipmentStatus status) { this.status = status; }
    public void setTotalQuantity(Integer totalQuantity) { this.totalQuantity = totalQuantity; }
    public void setRemark(String remark) { this.remark = remark; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
