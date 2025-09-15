package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "workitem_type_parameters")
public class WorkItemTypeParameters {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "workitem_type_Parameters_uid")
    private Long workItemTypeParametersId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "workitem_type_parameters_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "workitem_type_uid")
    private WorkItemType workItemType;
    @Column(name = "workitem_type_parameter")
    private String workItemTypeParameter;
    @Column(name = "workitem_type_value")
    private String workItemTypeValue;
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
