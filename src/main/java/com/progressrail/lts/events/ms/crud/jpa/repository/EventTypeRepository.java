package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface EventTypeRepository extends CrudRepository<EventType, Long>, JpaSpecificationExecutor<EventType> {
    EventType findByUuid(UUID uuid);

    EventType findByEventTypeCode(String eventTypeCode);

    List<EventType> findBySelectableAndStatusOrderBySeverityAsc(boolean selectable, String Status);

    EventType findFirstByWorkItemTypeEquals(WorkItemType workItemType);

    List<EventType> findAllByStatusAndDeleted(String status, Boolean deleted);

    List<EventType> findAllByUuidInAndStatusAndDeleted(UUID[] eventTypeUuids, String status, Boolean deleted);

}
