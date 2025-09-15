package com.progressrail.lts.events.ms.crud.jpa.repository;


import com.progressrail.lts.events.ms.crud.jpa.entity.EventParts;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import org.springframework.data.repository.CrudRepository;

import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

public interface EventPartsRepository extends CrudRepository<EventParts, Long> {
    EventParts findByUuid(UUID uuid);

    List<EventParts> findByEventWorkItem(EventWorkItem eventWorkItem);

    List<EventParts> findByEventWorkItem_EventWorkItemIdInAndStatusEquals(List<Long> eventWorkItemIds, String status);

    LinkedList<EventParts> findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsOrderByLastUpdatedDateDesc(Long eventWorkItemId, String status);

    List<EventParts> findAllByStatusAndDeleted(String status, Boolean deleted);
}
