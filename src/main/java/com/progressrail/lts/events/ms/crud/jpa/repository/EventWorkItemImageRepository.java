package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemImage;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EventWorkItemImageRepository extends CrudRepository<EventWorkItemImage, Long> {

    @Query(value = "SELECT nextval('lts_events.event_workitem_images_event_workitem_image_uid_seq')", nativeQuery = true)
    Long getNextImageSequenceId();
}
