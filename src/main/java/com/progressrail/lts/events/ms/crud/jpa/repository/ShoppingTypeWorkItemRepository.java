package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.ShoppingType;
import com.progressrail.lts.events.ms.crud.jpa.entity.ShoppingTypeWorkItem;
import com.progressrail.lts.events.ms.support.ShoppingTypeSummary;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ShoppingTypeWorkItemRepository extends CrudRepository<ShoppingTypeWorkItem, Long>, JpaSpecificationExecutor<ShoppingTypeWorkItem> {
    ShoppingTypeWorkItem findByUuid(UUID uuid);

    List<ShoppingTypeWorkItem> findByShoppingTypeAndReferenceIdIsNullAndWorkItemType_WorkItemCodeIn(ShoppingType shoppingType, String[] workItemTypeCodes);

    @Query("FROM ShoppingTypeWorkItem sw where sw.shoppingType.shoppingTypeId IN :shoppingTypeIds")
    List<ShoppingTypeWorkItem> findByShoppingTypeIds(@Param("shoppingTypeIds") List<Long> shoppingTypeIds);

    List<ShoppingTypeWorkItem> findAllByReferenceId(UUID uuid);

    List<ShoppingTypeWorkItem> findAllByReferenceIdAndShoppingType_ShopLocationUuid(UUID referenceUid, UUID shopLocationUuid);

    List<ShoppingTypeWorkItem> findByShoppingTypeAndReferenceIdIsNotNull(ShoppingType shoppingType);

    @EntityGraph(type = EntityGraph.EntityGraphType.FETCH, attributePaths = {"shoppingType", "workItemType", "shoppingType.eventType"})
    List<ShoppingTypeWorkItem> findAllByReferenceIdIn(List<UUID> referenceUuids);

    @Query("select sw.shoppingType FROM ShoppingTypeWorkItem sw JOIN ShoppingType st ON st.shoppingTypeId = " +
            "sw.shoppingType.shoppingTypeId JOIN EventWorkItem ew ON ew.uuid = sw.referenceId JOIN Event e ON " +
            "ew.event.eventId = e.eventId where e.uuid = :eventUuid and st.isPrimary = :primaryFlag")
    List<ShoppingType> findPrimaryShoppingTypeByEventUuid(UUID eventUuid, boolean primaryFlag);

    /*@Query("select new com.progressrail.lts.events.ms.support.ShoppingTypeSummary(sw.shoppingType.shoppingTypeCode, e.uuid)" +
            " sw.shoppingType FROM ShoppingTypeWorkItem sw JOIN ShoppingType st ON st.shoppingTypeId = " +
            "sw.shoppingType.shoppingTypeId JOIN EventWorkItem ew ON ew.uuid = sw.referenceId JOIN Event e ON " +
            "ew.event.eventId = e.eventId where e.uuid in (:eventUuids) and st.isPrimary = :primaryFlag")
    List<ShoppingTypeSummary> findPrimaryShoppingTypeByEventUuids(List<UUID> eventUuids, boolean primaryFlag);*/

    @Query("SELECT new com.progressrail.lts.events.ms.support.ShoppingTypeSummary(st.shoppingTypeCode, e.uuid) " +
            "FROM ShoppingTypeWorkItem sw " +
            "JOIN sw.shoppingType st " +
            "JOIN EventWorkItem ew ON ew.uuid = sw.referenceId " +
            "JOIN ew.event e " +
            "WHERE e.uuid IN :eventUuids " +
            "AND st.isPrimary = :primaryFlag")
    List<ShoppingTypeSummary> findPrimaryShoppingTypeByEventUuids(List<UUID> eventUuids, boolean primaryFlag);

    List<ShoppingTypeWorkItem> findAllByStatusAndDeleted(String status, Boolean deleted);
}
