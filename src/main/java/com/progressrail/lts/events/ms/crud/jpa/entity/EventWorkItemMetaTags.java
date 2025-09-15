package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_workitem_meta_tags")
public class EventWorkItemMetaTags {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_workitem_meta_tags_uid")
    private Long eventWorkItemMetaTagsId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "event_workitem_meta_tags_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "event_workitem_uid")
    private EventWorkItem eventWorkItem;
    @Column(name = "meta_date")
    private Date metaDate;
    @Column(name = "meta_tag_code_id")
    private UUID metaTagCodeUuid;
    @Column(name = "meta_tag_text")
    private String metaTagText;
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
