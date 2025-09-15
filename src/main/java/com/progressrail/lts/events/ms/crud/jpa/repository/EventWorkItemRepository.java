package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.support.EventRelease;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.*;
import java.util.stream.StreamSupport;

public interface EventWorkItemRepository extends CrudRepository<EventWorkItem, Long> {
    EventWorkItem findByUuid(UUID uuid);

    EventWorkItem findByEventWorkItemId(Long eventWorkItemId);

    List<EventWorkItem> findByEvent(Event event);

    List<EventWorkItem> findAllByEvent_UuidAndStatusNotAndDeletedNot(UUID eventUuid, String status, Boolean deleted);

    @Query("FROM EventWorkItem ew WHERE " +
            "ew.workItemType.shoppingTask = true AND ew.shoppingEvent.uuid = :shoppingEventUuid  AND " +
            "ew.status != :status AND ew.deleted = :deleted ORDER BY " +
            "ew.event.eventType.workItemType.displayOrder,ew.event.eventDate, ew.workItemDate")
    List<EventWorkItem> findByShoppingEventUuidAndStatusIsNotAndDeletedOrderByEventDate(UUID shoppingEventUuid, String status, boolean deleted);

    List<EventWorkItem> findByShoppingEvent(Event shoppingEvent);

    List<EventWorkItem> findByEventAndStatusIgnoreCase(Event event, String status);

    @Query("FROM EventWorkItem ew WHERE " +
            "ew.workItemType.shoppingTask = true AND ew.shoppingEvent.uuid = :shoppingEventUuid AND " +
            "ew.status = :status")
    List<EventWorkItem> findByShoppingEventAndStatus(UUID shoppingEventUuid, String status);

    List<EventWorkItem> findByShoppingEventAndStatusIgnoreCase(Event event, String status);

    List<EventWorkItem> findAllByUuidIn(Set<UUID> eventWorkItemUuids);

    @Query("FROM EventWorkItem ew WHERE " +
            "ew.event.eventId = :eventId AND ew.workItemDescription like %:workItemDescription%")
    List<EventWorkItem> searchByByEventAndWorkItemDescriptionLike(Long eventId, String workItemDescription);

    List<EventWorkItem> findAllByEvent_UuidAndStatus(UUID eventUuid, String status);

    List<EventWorkItem> findAllByEvent_UuidAndStatusIsNot(UUID eventUuid, String status);

    List<EventWorkItem> findAllByEvent_UuidInAndStatusIsNot(List<UUID> eventUuids, String status);


    List<EventWorkItem> findAllByEventWorkItemIdIn(Set<Long> eventWorkItemIds);

    @Query("FROM EventWorkItem ew WHERE " +
            "ew.event.eventId IN :eventIds AND ew.workItemDescription like %:workItemDescription%")
    List<EventWorkItem> searchByEventUuidsAndWorkItemDescriptionLike(Set<Long> eventIds, String workItemDescription);

    List<EventWorkItem> findByEvent_UuidInAndStatusIgnoreCase(List<UUID> eventUuids, String status);

    @Query("FROM EventWorkItem ew WHERE " +
            "ew.workItemType.shoppingTask = true AND ew.shoppingEvent.uuid IN (:shoppingEventUuids) AND " +
            "ew.status != :status AND ew.deleted = :deleted ORDER BY " +
            "ew.workItemType.displayOrder,ew.event.eventDate, ew.workItemDate")
    @EntityGraph(type = EntityGraph.EntityGraphType.FETCH, attributePaths = {"event", "shoppingEvent", "workItemType", "event.eventType", "shoppingEvent.eventType"})
    List<EventWorkItem> findByShoppingEventUuidsOrderByEventDate(List<UUID> shoppingEventUuids, String status, boolean deleted);

    List<EventWorkItem> findByReferenceIdInAndStatusIgnoreCase(List<UUID> eventUuids, String status);

    default <S extends EventWorkItem> List<S> saveWorkItems(Iterable<S> entities, LinkedHashMap<Integer, EventRelease> eventReleaseMap) {
        List<S> result = new ArrayList<>();
        List<S> entityList = StreamSupport.stream(entities.spliterator(), false).toList();

        List<EventRelease> eventReleaseList = new ArrayList<>(eventReleaseMap.values());
        ListIterator<EventRelease> eventReleaseIterator = eventReleaseList.listIterator();


        for (S entity : entityList) {
            S savedEntity = save(entity);
            if (eventReleaseIterator.hasNext()) {
                EventRelease eventRelease = eventReleaseIterator.next();
                eventRelease.getEvent().setEventWorkItemId(savedEntity.getEventWorkItemId());
            }

            result.add(savedEntity);
        }

        return result;
    };

    List<EventWorkItem> findAllByStatusAndDeleted(String status, Boolean deleted);

    @Query("""
            SELECT ewi
                          FROM EventWorkItem ewi
                          JOIN EventWorkItem e ON e.shoppingEvent.eventId = (
                              SELECT ew.shoppingEvent.eventId
                              FROM EventWorkItem ew
                              WHERE ew.eventWorkItemId = :eventWorkItemUid
                              AND ew.shoppingEvent IS NOT NULL
                          )
                          WHERE ewi.deleted = false
                          AND ewi.eventWorkItemId = e.eventWorkItemId
                          AND ewi.event.eventId NOT IN (
                              SELECT ew.shoppingEvent.eventId
                              FROM EventWorkItem ew
                              WHERE ew.eventWorkItemId = :eventWorkItemUid
                              AND ew.shoppingEvent IS NOT NULL
                          )
                          ORDER BY ewi.workItemType.displayOrder ASC, ewi.createdDate DESC
            """)
    @EntityGraph(type = EntityGraph.EntityGraphType.FETCH, attributePaths = {"event", "shoppingEvent", "workItemType", "event.eventType", "shoppingEvent.eventType", "event.eventType.workItemType", "shoppingEvent.eventType.workItemType"})
    List<EventWorkItem> findNonShoppingEventWorkItemsByShoppingEvent(@Param("eventWorkItemUid") Long eventWorkItemUid);


    @Query("""
    SELECT e 
    FROM EventWorkItem e 
    WHERE e.uuid IN :uuids 
       OR e.duplicateEventWorkItemId IN (
            SELECT ew.eventWorkItemId 
            FROM EventWorkItem ew 
            WHERE ew.uuid IN :uuids
       )
    """)
    List<EventWorkItem> findAllEventWorkItemsAndAlreadyLinkedEventWorkItemsByWorkItemIds(@Param("uuids") Set<UUID> uuids);

    Set<EventWorkItem> findAllByDuplicateEventWorkItemIdEqualsAndStatusIsNotAndDeleted(Long parentWorkItemId, String status, Boolean deleted);

}
