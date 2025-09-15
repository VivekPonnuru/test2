package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemMetaTags;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface EventWorkItemMetaTagsRepository extends CrudRepository<EventWorkItemMetaTags, Long> {
    EventWorkItemMetaTags findByUuid(UUID uuid);

    List<EventWorkItemMetaTags> findByEventWorkItemInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(List<EventWorkItem> eventWorkItems, List<UUID> metaTagCodeUuids, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findByEventWorkItem_UuidEqualsAndMetaTagCodeUuidEqualsAndStatusEqualsAndDeleted(UUID eventWorkItemUuid,
                                                                                                                          UUID metaTagCodeUuid, String status, boolean deletedFlag);

    @EntityGraph(type = EntityGraph.EntityGraphType.FETCH, attributePaths = {"eventWorkItem"})
    List<EventWorkItemMetaTags> findByEventWorkItemUuidInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
            Collection<UUID> eventWorkItemUuids,
            Collection<UUID> metaTagCodeUuids,
            String status,
            boolean deleted
    );

    EventWorkItemMetaTags findByEventWorkItemAndMetaTagCodeUuid(EventWorkItem eventWorkItem, UUID metaTagCodeUuid);

    Set<EventWorkItemMetaTags> findAllByEventWorkItem_EventWorkItemIdInAndStatusEquals(Set<Long> eventWorkItemUids, String status);

    Set<EventWorkItemMetaTags> findAllByEventWorkItem_EventWorkItemIdInAndMetaTagCodeUuidIn(Set<Long> eventWorkItemUids, Set<UUID> metaTagCodeUuids);

    EventWorkItemMetaTags findByEventWorkItem_EventWorkItemIdEqualsAndMetaTagCodeUuidInAndStatusEquals(
            Long eventWorkItemUid, Set<UUID> predictionUuids, String status);

    List<EventWorkItemMetaTags> findByEventWorkItem_UuidEqualsAndStatusEqualsAndDeleted(UUID eventWorkItemUuid, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsAndDeleted(Long eventWorkItemId, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findByEventWorkItem_EventWorkItemIdInAndMetaTagCodeUuidInAndStatusEqualsAndDeletedOrderByLastUpdatedDate(Set<Long> eventWorkItemIds, Set<UUID> metaTagCodeUuids, String status, boolean deletedFlag);

    Set<EventWorkItemMetaTags> findAllByEventWorkItemInAndStatusEqualsAndDeleted(List<EventWorkItem> eventWorkItems, String status, boolean deletedFlag);

    @Query("FROM EventWorkItemMetaTags ewmt JOIN EventWorkItem ew ON ew.eventWorkItemId = ewmt.eventWorkItem.eventWorkItemId " +
            "JOIN Event e ON ew.event.eventId = e.eventId where e.uuid = :eventUuid and ewmt.metaTagCodeUuid = :metaTagCodeUuid " +
            "and ewmt.status = :status and ewmt.deleted = :deletedFlag order by ewmt.lastUpdatedDate desc")
    List<EventWorkItemMetaTags> findAllByEventAndMetaTagCodeAndStatusAndDeleted(UUID eventUuid, UUID metaTagCodeUuid, String status, boolean deletedFlag);

    @Query("FROM EventWorkItemMetaTags ewmt JOIN EventWorkItem ew ON ew.eventWorkItemId = ewmt.eventWorkItem.eventWorkItemId " +
            "JOIN Event e ON ew.event.eventId = e.eventId where e.uuid in (:eventUuids) and ewmt.metaTagCodeUuid = :metaTagCodeUuid " +
            "and ewmt.status = :status and ewmt.deleted = :deletedFlag order by ewmt.lastUpdatedDate desc")
    List<EventWorkItemMetaTags> findAllByEventsAndMetaTagCodeAndStatusAndDeleted(List<UUID> eventUuids, UUID metaTagCodeUuid, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findAllByEventWorkItem_UuidEqualsAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
            UUID evenWorkItemUuid, List<UUID> metaTagCodeUuids, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findAllByEventWorkItem_UuidInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
            Set<UUID> evenWorkItemUuids, List<UUID> metaTagCodeUuids, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findAllByEventWorkItem_UuidInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
            List<UUID> eventWorkItemUuids, List<UUID> metaTagCodeUuids, String status, boolean deletedFlag);

    Set<EventWorkItemMetaTags> findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(List<Long> eventWorkItemIds, String status, boolean deletedFlag);

    List<EventWorkItemMetaTags> findAllByStatusAndDeleted(String status, Boolean deleted);
}
