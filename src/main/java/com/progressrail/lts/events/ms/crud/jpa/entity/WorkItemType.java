package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "workitem_type")
public class WorkItemType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "workitem_type_uid")
    private Long workItemTypeId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "workitem_type_id")
    private UUID uuid;
    @Column(name = "workitem_code")
    private String workItemCode;
    @Column(name = "workitem_description")
    private String workItemDescription;
    @Column(name = "display_order")
    private Integer displayOrder;
    @Column(name = "shopping_task")
    private Boolean shoppingTask;
    @Column(name = "create_during_shopping")
    private String createDuringShopping;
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
