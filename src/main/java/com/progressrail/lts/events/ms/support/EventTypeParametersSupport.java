package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventTypeParametersDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventTypeParameters;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventTypeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class EventTypeParametersSupport {

    @Autowired
    private EventTypeSupport eventTypeSupport;

    @Autowired
    private EventTypeRepository eventTypeRepository;

    @Autowired
    private EventsUtils eventsUtils;

    public EventTypeParametersDto mapEventTypeParametersToEventTypeParametersDto(EventTypeParameters eventTypeParameters) {
        EventTypeParametersDto eventTypeParametersDto = EventTypeParametersDto.builder().build();
        eventTypeParametersDto.setUuid(String.valueOf(eventTypeParameters.getUuid()));
        if(Objects.nonNull(eventTypeParameters.getEventType())) {
            eventTypeParametersDto.setEventType(eventTypeSupport.mapEventTypeToEventTypeDto(eventTypeParameters.getEventType()));
        }
        eventTypeParametersDto.setEventTypeParameter(eventTypeParameters.getEventTypeParameter());
        eventTypeParametersDto.setEventTypeValue(eventTypeParameters.getEventTypeValue());
        eventTypeParametersDto.setStatus(eventTypeParameters.getStatus());
        eventTypeParametersDto.setIsDeleted(eventTypeParameters.getDeleted());
        eventTypeParametersDto.setCreatedBy(eventTypeParameters.getCreatedBy());
        eventTypeParametersDto.setLastUpdatedBy(eventTypeParameters.getLastUpdatedBy());
        eventTypeParametersDto.setCreatedDate(eventTypeParameters.getCreatedDate());
        eventTypeParametersDto.setLastUpdatedDate(eventTypeParameters.getLastUpdatedDate());

        return eventTypeParametersDto;
    }

    public EventTypeParameters mapEventTypeParametersDtoToEventTypeParameters(EventTypeParametersDto eventTypeParametersDto) {
        EventTypeParameters eventTypeParameters = new EventTypeParameters();
        if(Objects.nonNull(eventTypeParametersDto.getEventType())) {
            eventTypeParameters.setEventType(eventTypeRepository.findByUuid(eventsUtils.getUuidFromString(eventTypeParametersDto.getEventType().getUuid())));
        }
        eventTypeParameters.setEventTypeParameter(eventTypeParametersDto.getEventTypeParameter());
        eventTypeParameters.setEventTypeValue(eventTypeParametersDto.getEventTypeValue());
        eventTypeParameters.setStatus(StatusList.Active.name());
        eventTypeParameters.setDeleted(eventTypeParametersDto.getIsDeleted());
        eventTypeParameters.setCreatedBy(eventTypeParametersDto.getCreatedBy());
        eventTypeParameters.setLastUpdatedBy(eventTypeParametersDto.getLastUpdatedBy());

        return eventTypeParameters;
    }

    public void mapEventTypeParametersDtoToEventTypeParameters(EventTypeParameters eventTypeParameters, EventTypeParametersDto eventTypeParametersDto) {
        if(Objects.nonNull(eventTypeParametersDto.getEventType())) {
            eventTypeParameters.setEventType(eventTypeRepository.findByUuid(eventsUtils.getUuidFromString(eventTypeParametersDto.getEventType().getUuid())));
        }
        eventTypeParameters.setEventTypeParameter(eventTypeParametersDto.getEventTypeParameter());
        eventTypeParameters.setEventTypeValue(eventTypeParametersDto.getEventTypeValue());
        eventTypeParameters.setDeleted(eventTypeParametersDto.getIsDeleted());
        eventTypeParameters.setCreatedBy(eventTypeParametersDto.getCreatedBy());
        eventTypeParameters.setLastUpdatedBy(eventTypeParametersDto.getLastUpdatedBy());
    }

}
