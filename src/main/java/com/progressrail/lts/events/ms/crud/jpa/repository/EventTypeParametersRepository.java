package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.EventTypeParameters;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface EventTypeParametersRepository extends CrudRepository<EventTypeParameters, Long> , JpaSpecificationExecutor<EventTypeParameters> {
    EventTypeParameters findByUuid(UUID uuid);

    List<EventTypeParameters> findByEventTypeParameterIn(List<String> eventTypeParameter);

    List<EventTypeParameters> findAllByStatusAndDeleted(String status, Boolean deleted);

    List<EventTypeParameters> findAllByStatusAndDeletedAndEventType_EventTypeId(String status, Boolean deleted, Long eventTypeUid);

    List<EventTypeParameters> findAllByStatusAndDeletedAndEventTypeParameterAndEventType_EventTypeIdIn(String status, Boolean deleted, String eventTypeParameter, List<Long> eventTypeUids);

    List<EventTypeParameters> findAllByStatusAndDeletedAndEventTypeParameter(String status, Boolean deleted, String eventTypeParameter);
}
