package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_type")
public class EventType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_type_uid")
    private Long eventTypeId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "event_type_id")
    private UUID uuid;
    @Column(name = "event_type_code")
    private String eventTypeCode;
    @Column(name = "event_type_description")
    private String eventTypeDescription;
    @ManyToOne
    @JoinColumn(name = "workitem_type_uid")
    private WorkItemType workItemType;
    @Column(name = "severity")
    private Integer severity;
    @Column(name = "selectable")
    private Boolean selectable;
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
