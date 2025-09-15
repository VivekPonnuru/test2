package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "modification_type")
public class ModificationType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "modification_type_uid")
    private Long modificationTypeId;

    @Generated(GenerationTime.INSERT)
    @Column(name = "modification_type_id")
    private UUID uuid;

    @Column(name = "description")
    private String description;

    @Column(name = "number_template")
    private String numberTemplate;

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
