package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "modification")
public class Modification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "modification_uid")
    private Long modificationId;

    @Generated(GenerationTime.INSERT)
    @Column(name = "modification_id")
    private UUID uuid;

    @Column(name = "modification_number")
    private String modificationNumber;

    @Column(name = "modification_title")
    private String modificationTitle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modification_type_uid")
    private ModificationType modificationType;

    @Column(name = "mod_group")
    private String modificationGroup;

    @Column(name = "mod_seq_num")
    private Long modificationSequenceNumber;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "mod_created_date")
    private Date modificationCreatedDate;

    @Column(name = "mod_closed_date")
    private Date modificationClosedDate;

    @Column(name = "mod_parent_uid")
    private UUID modificationParentId;

    @Column(name = "mod_metric_id")
    private UUID modificationMetricId;

    @Column(name = "mod_metric_date")
    private Date modificationMetricDate;

    @Column(name = "mod_metric_value")
    private Long modificationMetricValue;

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
