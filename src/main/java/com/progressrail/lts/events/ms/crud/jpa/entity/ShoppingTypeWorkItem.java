package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "shopping_type_workitem")
public class ShoppingTypeWorkItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shopping_type_workitem_uid")
    private Long shoppingTypeWorkItemId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "shopping_type_workitem_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "shopping_type_uid")
    private ShoppingType shoppingType;
    @ManyToOne
    @JoinColumn(name = "workitem_type_uid")
    private WorkItemType workItemType;
    @Column(name = "workitem_description")
    private String workItemDescription;
    @Column(name = "fleet_id")
    private UUID fleetUuid;
    @Column(name = "display_order")
    private Integer displayOrder;
    @Column(name = "reference_id")
    private UUID referenceId;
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
