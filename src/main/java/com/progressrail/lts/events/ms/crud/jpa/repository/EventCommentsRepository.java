package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.EventComments;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import org.springframework.data.repository.CrudRepository;

import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

public interface EventCommentsRepository extends CrudRepository<EventComments, Long> {
    EventComments findByUuid(UUID uuid);

    List<EventComments> findByEventWorkItem(EventWorkItem eventWorkItem);

    List<EventComments> findByEventWorkItem_UuidIn(List<UUID> eventWorkItemUuids);

    List<EventComments> findAllByEventWorkItemEqualsOrderByLastUpdatedDate(EventWorkItem eventWorkItem);

    List<EventComments> findAllByEventWorkItem_EventWorkItemIdInOrderByLastUpdatedDate(List<Long> eventWorkItemIds);

    List<EventComments> findByEventWorkItem_UuidInAndStatusEquals(List<UUID> eventWorkItemUuids, String status);

    LinkedList<EventComments> findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsOrderByLastUpdatedDateDesc(Long eventWorkItemUid, String status);

    List<EventComments> findAllByStatusAndDeleted(String status, Boolean deleted);

    List<EventComments> findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(List<Long> eventWorkItemIds, String status, boolean deletedFlag);

}
