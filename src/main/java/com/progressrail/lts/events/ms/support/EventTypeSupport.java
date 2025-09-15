package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventTypeRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Component
public class EventTypeSupport {

    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private EventTypeRepository eventTypeRepository;

    /**
     * Map EventType to EventTypeDto
     *
     * @param eventType EventType
     * @return EventTypeDto
     */
    public EventTypeDto mapEventTypeToEventTypeDto(EventType eventType) {
        EventTypeDto eventTypeDto = EventTypeDto.builder().build();
        eventTypeDto.setUuid(String.valueOf(eventType.getUuid()));
        eventTypeDto.setEventTypeCode(eventType.getEventTypeCode());
        eventTypeDto.setEventTypeDescription(eventType.getEventTypeDescription());
        if(Objects.nonNull(eventType.getWorkItemType())) {
            eventTypeDto.setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(eventType.getWorkItemType()));
        }
        eventTypeDto.setSeverity(eventType.getSeverity());
        eventTypeDto.setSelectable(eventType.getSelectable());
        eventTypeDto.setStatus(eventType.getStatus());
        eventTypeDto.setIsDeleted(eventType.getDeleted());
        eventTypeDto.setCreatedBy(eventType.getCreatedBy());
        eventTypeDto.setLastUpdatedBy(eventType.getLastUpdatedBy());
        eventTypeDto.setCreatedDate(eventType.getCreatedDate());
        eventTypeDto.setLastUpdatedDate(eventType.getLastUpdatedDate());

        return eventTypeDto;
    }

    public EventType mapEventTypeDtoToEventType(EventTypeDto eventTypeDto) {
        EventType eventType = new EventType();
        eventType.setEventTypeCode(eventTypeDto.getEventTypeCode());
        eventType.setEventTypeDescription(eventTypeDto.getEventTypeDescription());
        if(Objects.nonNull(eventTypeDto.getWorkItemType())) {
            eventType.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(eventTypeDto.getWorkItemType().getUuid())));
        }
        eventType.setSeverity(eventTypeDto.getSeverity());
        eventType.setSelectable(eventTypeDto.getSelectable());
        eventType.setStatus(StatusList.Active.name());
        eventType.setDeleted(eventTypeDto.getIsDeleted());
        eventType.setCreatedBy(eventTypeDto.getCreatedBy());
        eventType.setLastUpdatedBy(eventTypeDto.getLastUpdatedBy());

        return eventType;
    }

    public void mapEventTypeDtoToEventType(EventType eventType, EventTypeDto eventTypeDto) {
        eventType.setEventTypeCode(eventTypeDto.getEventTypeCode());
        eventType.setEventTypeDescription(eventTypeDto.getEventTypeDescription());
        if(Objects.nonNull(eventTypeDto.getWorkItemType())) {
            eventType.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(eventTypeDto.getWorkItemType().getUuid())));
        }
        eventType.setSeverity(eventTypeDto.getSeverity());
        eventType.setSelectable(eventTypeDto.getSelectable());
        eventType.setDeleted(eventTypeDto.getIsDeleted());
        eventType.setCreatedBy(eventTypeDto.getCreatedBy());
        eventType.setLastUpdatedBy(eventTypeDto.getLastUpdatedBy());
    }

    public EventType validateAndGetEventType(EventDto eventDto) {
        if (Objects.nonNull(eventDto.getEventType())) {
            EventType eventType = eventTypeRepository.findByUuid(eventsUtils.getUuidFromString(eventDto.getEventType().getUuid()));
            if (Objects.nonNull(eventType)) {
                return eventType;
            }
            throw new ResourceNotFoundException(String.format(EVENT_TYPE_NOT_AVAILABLE, eventDto.getEventType().getUuid()));
        }
        throw new ResourceNotFoundException(EVENT_TYPE_MANDATORY);
    }

    public static EventTypeMasterDto buildEventTypeMasterDto(EventTypeMasterDto eventTypeMaster) {
        EventTypeMasterDto eventTypeMasterDto = new EventTypeMasterDto();
        eventTypeMasterDto.setEventType(eventTypeMaster.getEventType());
        eventTypeMasterDto.setWorkItemTypeParameters(eventTypeMaster.getWorkItemTypeParameters());
        eventTypeMasterDto.setEventTypeParameters(eventTypeMaster.getEventTypeParameters());
        return eventTypeMasterDto;
    }

    public static void validateEventTypeFields(EventTypeDto eventTypeDto) {
        if (StringUtils.isBlank(eventTypeDto.getEventTypeCode())) {
            throw new ValidationException(ERROR_EVENT_TYPE_CODE);
        }

        if (StringUtils.isBlank(eventTypeDto.getCreatedBy())) {
            throw new ValidationException(ERROR_CREATED_BY);
        }
    }
}
