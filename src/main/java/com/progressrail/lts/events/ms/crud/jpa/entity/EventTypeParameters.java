package com.progressrail.lts.events.ms.crud.jpa.entity;

import lombok.Data;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;

import javax.persistence.*;
import java.util.Date;
import java.util.UUID;

@Data
@Entity
@Table(name = "event_type_parameters")
public class EventTypeParameters {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_type_Parameters_uid")
    private Long eventTypeParametersId;
    @Generated(GenerationTime.INSERT)
    @Column(name = "event_type_parameters_id")
    private UUID uuid;
    @ManyToOne
    @JoinColumn(name = "event_type_uid")
    private EventType eventType;
    @Column(name = "event_type_parameter")
    private String eventTypeParameter;
    @Column(name = "event_type_value")
    private String eventTypeValue;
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
