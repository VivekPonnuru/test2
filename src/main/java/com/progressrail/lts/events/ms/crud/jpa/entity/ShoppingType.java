package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "shopping_type")
public class ShoppingType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shopping_type_uid")
    private Long shoppingTypeId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "shopping_type_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "event_type_uid")
    private EventType eventType;
    @Column(name = "shopping_type_code")
    private String shoppingTypeCode;
    @Column(name = "shopping_type_description")
    private String shoppingTypeDescription;
    @Column(name = "shop_location_id")
    private UUID shopLocationUuid;
    @Column(name = "is_primary")
    private Boolean isPrimary;
    @Column(name = "maintenance")
    private Boolean maintenance;
    @Column(name = "status")
    private String status;
    @Column(name = "deleted")
    private Boolean deleted;
    @Column(name = "created_by")
    private String createdBy;
    @Column(name = "last_updated_by")
    private String lastUpdatedBy;
    @Generated(GenerationTime.INSERT)
    @Column(name = "created_date")
    private Date createdDate;
    @Generated(GenerationTime.INSERT)
    @Column(name = "last_updated_date")
    private Date lastUpdatedDate;
}
