package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_uid")
    private Long eventId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "event_id")
    private UUID uuid;
    @Column(name = "asset_id")
    private UUID assetUuid;
    @ManyToOne
    @JoinColumn(name = "event_type_uid")
    private EventType eventType;
    @Column(name = "event_description")
    private String eventDescription;
    @Column(name = "event_date")
    private Date eventDate;
    @Column(name = "event_location")
    private String eventLocation;
    @Column(name = "event_close_date")
    private Date eventCloseDate;
    @Column(name = "reference_id")
    private UUID referenceId;
    @Column(name = "event_workitem_uid")
    private Long eventWorkItemId;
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
    @Column(name = "system_closed_date")
    private Date systemClosedDate;
    @Column(name = "xref_hisid")
    private String xRefHistoryId;
    @Column(name = "xref_shoppingid")
    private String xRefShoppingId;
}
