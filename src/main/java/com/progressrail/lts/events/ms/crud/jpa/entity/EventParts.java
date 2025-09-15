package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_parts")
public class EventParts {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_parts_uid")
    private Long eventPartsId;

    @Generated(GenerationTime.INSERT)
    @Column(name = "event_parts_id")
    private UUID uuid;

    @ManyToOne
    @JoinColumn(name = "event_workitem_uid")
    private EventWorkItem eventWorkItem;

    @Column(name = "part_number")
    private String partNumber;

    @Column(name = "part_description")
    private String partDescription;

    @Column(name = "serialnumber_out")
    private String serialNumberOut;

    @Column(name = "serialnumber_in")
    private String serialNumberIn;

    @Column(name = "position")
    private String position;

    @Column(name = "quanity")
    private Integer quantity;

    @Column(name = "misc_info")
    private String miscInfo;

    @Column(name = "meta_tag_code_id")
    private UUID metaTagCodeUuid;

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
