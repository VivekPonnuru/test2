package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface EventRepository extends PagingAndSortingRepository<Event, Long>, JpaSpecificationExecutor<Event> {
    Event findByUuid(UUID uuid);

    Event findByAssetUuidAndStatusEqualsIgnoreCase(UUID assetUuid, String status);

    List<Event> findByAssetUuidAndStatusIn(UUID assetUuid, List<String> status);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndStatus(UUID closeOutLocationUuid, String eventTypeCode, String status);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status and e.eventCloseDate >= :eventCloseDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndStatusAndEventCloseDate(UUID closeOutLocationUuid, String eventTypeCode, String status, Date eventCloseDate);

    @Query("FROM Event e where e.eventType.workItemType.workItemCode IN (:workItemCodes) and (e.eventDate >= :eventDate and e.eventDate <= :endDate) and e.assetUuid in :assetUuids and e.status != :status and e.deleted = :deleted")
    List<Event> findAllByEventDateAndWorkItemTypesAndAssetsAndStatusIsNotAndDeleted(List<String> workItemCodes, Date eventDate, Date endDate, Set<UUID> assetUuids, String status, boolean deleted);

    List<Event> findAllByAssetUuidAndEventDateBetweenAndEventType_EventTypeCodeInAndStatusIsNotAndDeleted(UUID assetUuid, Date startDate, Date eventDate, String[] eventTypes, String status, boolean deleted);

    @Query("FROM Event e where e.referenceId = :referenceId and (e.status = 'OPEN' or e.status = 'CLOSED')")
    List<Event> findByReferenceIdAndStatus(@Param("referenceId") UUID referenceId);

    Event findByUuidAndAssetUuid(UUID eventId, UUID assetId);

    List<Event> findByReferenceIdInAndStatusIn(List<UUID> referenceId, List<String> status);

    Page<Event> findByReferenceIdAndDeleted(UUID referenceId, Pageable pageable, Boolean deleted);

    List<Event> findByReferenceIdAndDeleted(UUID referenceId, Boolean deleted);

    Event findByStatusAndAssetUuidAndEventType_EventTypeCode(String status, UUID assetId, String eventTypeCode);

    List<Event> findByAssetUuidAndReferenceId(UUID assetId, UUID referenceId);

    Event findByUuidAndStatus(UUID uuid, String status);

    List<Event> findByAssetUuidAndReferenceIdAndEventType(UUID assetId, UUID referenceId, EventType eventType);

    List<Event> findByAssetUuidAndEventTypeAndStatus(UUID assetUuid, EventType eventType, String status);

    List<Event> findByAssetUuidAndEventTypeAndReferenceIdIsNotNullAndStatus(UUID assetUuid, EventType eventType, String status);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status and e.eventCloseDate >= :startDate and e.eventCloseDate <= :endDate")
    Set<Event> getEventsByLocationAndEventTypeAndStatusAndCloseDateBetween(UUID closeOutLocationUuid, String eventTypeCode, String status, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status and e.eventDate >= :startDate and e.eventDate <= :endDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndStatusAndEventDateBetween(UUID closeOutLocationUuid, String eventTypeCode, String status, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid is NOT NULL and e.assetUuid = :assetUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status and e.eventDate >= :startDate and e.eventDate <= :endDate")
    Set<Event> findAllByAssetAndEventTypeAndStatusAndDatesAndCloseOutLocationNotNull(UUID assetUuid, String eventTypeCode, String status, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid is NOT NULL and e.assetUuid = :assetUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status")
    Set<Event> findAllByAssetAndEventTypeAndStatusAndCloseOutLocationNotNull(UUID assetUuid, String eventTypeCode, String status);


    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status and e.eventDate <= :eventDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndStatusAndEventDateBefore(UUID closeOutLocationUuid, String eventTypeCode, String status, Date eventDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.status = :status and e.eventDate <= :eventDate and e.eventCloseDate >= :eventCloseDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndStatusAndEventDateBeforeAndEventCloseDateAfter(UUID closeOutLocationUuid, String eventTypeCode, String status, Date eventDate, Date eventCloseDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.eventDate >= :startDate and e.eventDate <= :endDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndEventDateBetween(UUID closeOutLocationUuid, String eventTypeCode, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and e.eventType.eventTypeCode = :eventTypeCode and e.eventCloseDate >= :startDate and e.eventCloseDate <= :endDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndEventTypeCodeAndEventCloseDateBetween(UUID closeOutLocationUuid, String eventTypeCode, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId JOIN EventWorkItemMetaTags ewmt ON ewmt.eventWorkItem.eventWorkItemId = ew.eventWorkItemId where ew.closeoutLocationUuid = :closeOutLocationUuid and ewmt.metaDate >= :startDate and ewmt.metaDate <= :endDate and ewmt.metaTagCodeUuid IN :metaTagCodeUuids")
    Set<Event> fetchUnitsPredicted(UUID closeOutLocationUuid, Date startDate, Date endDate, Set<UUID> metaTagCodeUuids);

    Event findFirstByAssetUuidAndEventDateAndEventType_EventTypeCodeAndDeleted(UUID assetUuid, Date eventDate, String eventTypeCode, boolean deleted);

    List<Event> findAllByxRefHistoryIdIn(List<String> xRefHistoryIdList);

    @Override
    @EntityGraph(type = EntityGraph.EntityGraphType.FETCH, attributePaths = {"eventType", "eventType.workItemType"})
    Page<Event> findAll(@Nullable Specification<Event> spec, Pageable pageable);

    @Override
    @EntityGraph(type = EntityGraph.EntityGraphType.FETCH, attributePaths = {"eventType", "eventType.workItemType"})
    List<Event> findAll(@Nullable Specification<Event> spec);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.status = :status")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatus(UUID closeOutLocationUuid, String workItemCode, String status);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.status = :status and e.eventCloseDate >= :eventCloseDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventCloseDate(UUID closeOutLocationUuid, String workItemCode, String status, Date eventCloseDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.status = :status and e.eventDate >= :startDate and e.eventDate <= :endDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventDateBetween(UUID closeOutLocationUuid, String workItemCode, String status, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.status = :status and e.eventDate <= :eventDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventDateBefore(UUID closeOutLocationUuid, String workItemCode, String status, Date eventDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.status = :status and e.eventDate <= :eventDate and e.eventCloseDate >= :eventCloseDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventDateBeforeAndEventCloseDateAfter(UUID closeOutLocationUuid, String workItemCode, String status, Date eventDate, Date eventCloseDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.eventDate >= :startDate and e.eventDate <= :endDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndEventDateBetween(UUID closeOutLocationUuid, String workItemCode, Date startDate, Date endDate);

    @Query("FROM Event e JOIN EventWorkItem ew ON ew.event.eventId = e.eventId where ew.closeoutLocationUuid = :closeOutLocationUuid and ew.workItemType.workItemCode = :workItemCode and e.eventCloseDate >= :startDate and e.eventCloseDate <= :endDate")
    Set<Event> findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndEventCloseDateBetween(UUID closeOutLocationUuid, String workItemCode, Date startDate, Date endDate);

    List<Event> findAllByStatusAndDeleted(String status, Boolean deleted);

    List<Event> findAllByStatusAndDeletedAndEventType_EventTypeId(String status, Boolean deleted, Long eventTypeUid);

    List<Event> findByAssetUuidAndEventCloseDateAndEventType_EventTypeCode(UUID assetUuid, Date eventCloseDate, String eventTypeCode);
}
