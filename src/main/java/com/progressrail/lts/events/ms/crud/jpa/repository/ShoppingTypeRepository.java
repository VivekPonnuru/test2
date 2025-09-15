package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import com.progressrail.lts.events.ms.crud.jpa.entity.ShoppingType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ShoppingTypeRepository extends CrudRepository<ShoppingType, Long>, JpaSpecificationExecutor<ShoppingType> {
    ShoppingType findByUuid(UUID uuid);

    ShoppingType findByEventType(EventType eventType);

    List<ShoppingType> findByShopLocationUuid(UUID shopLocationUuid);

    List<ShoppingType> findByShopLocationUuidIn(List<UUID> shopLocationUuids);

    ShoppingType findByShoppingTypeId(Long shoppingTypeId);

    List<ShoppingType> findByShopLocationUuidAndIsPrimaryTrue(UUID shopLocationUuid);

    List<ShoppingType> findAllByUuidIn(Set<UUID> uuidList);

    List<ShoppingType> findAllByStatusAndDeleted(String status, Boolean deleted);

    List<ShoppingType> findAllByStatusAndDeletedAndEventType_EventTypeId(String status, Boolean deleted, Long eventTypeUid);
}
