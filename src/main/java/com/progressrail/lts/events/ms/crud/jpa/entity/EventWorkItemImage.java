package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_workitem_images")
public class EventWorkItemImage {

    @Id
    @Column(name = "event_workitem_image_uid", nullable = false, updatable = false)
    private Long eventWorkItemImageId;

    @Column(name = "event_workitem_image_id")
    private UUID uuid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_workitem_uid", nullable = false)
    private EventWorkItem eventWorkitem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_uid")
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shopping_event_uid")
    private Event shoppingEvent;

    @Column(name = "image_url", nullable = false)
    private String imageUrl;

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
