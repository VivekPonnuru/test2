package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_comments")
public class EventComments {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_comments_uid")
    private Long eventCommentsId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "event_comments_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "event_workitem_uid")
    private EventWorkItem eventWorkItem;
    @Column(name = "comment_date")
    private Date commentDate;
    @Column(name = "comment_text")
    private String commentText;
    @Column(name = "comment_type")
    private String commentType;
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
