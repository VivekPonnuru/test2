package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_workitem")
public class EventWorkItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_workitem_uid")
    private Long eventWorkItemId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "event_workitem_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "workitem_type_uid")
    private WorkItemType workItemType;
    @ManyToOne
    @JoinColumn(name = "event_uid")
    private Event event;
    @ManyToOne
    @JoinColumn(name = "shopping_event_uid")
    private Event shoppingEvent;
    @Column(name = "duplicate_event_uid")
    private Long duplicateEventWorkItemId;
    @Column(name = "workitem_description")
    private String workItemDescription;
    @Column(name = "workitem_date")
    private Date workItemDate;
    @Column(name = "workitem_metric_id")
    private UUID workItemMetricUuid;
    @Column(name = "closeout_description")
    private String closeoutDescription;
    @Column(name = "closeout_location_id")
    private UUID closeoutLocationUuid;
    @Column(name = "closeout_location_other")
    private String closeoutLocationOther;
    @Column(name = "closeout_date")
    private Date closeoutDate;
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
    @Column(name = "closed_by")
    private String closedBy;
    @Column(name = "system_closed_date")
    private Date systemClosedDate;

}
