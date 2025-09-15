package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventPartsDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventParts;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.EVENT_WORK_ITEM_MANDATORY;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.EVENT_WORK_ITEM_NOT_AVAILABLE;

@Component
public class EventPartsSupport {

    @Autowired
    private EventWorkItemSupport eventWorkItemSupport;

    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    /**
     * Converting the EventParts to EventPartsDto
     * @param eventParts
     *
     * @return EventPartsDto
     */
    public EventPartsDto mapEventPartsToEventPartsDto(EventParts eventParts) {
        EventPartsDto eventPartsDto = EventPartsDto.builder().build();

        if(Objects.nonNull(eventParts.getUuid())) {
            eventPartsDto.setUuid(String.valueOf(eventParts.getUuid()));
        }

        if (ObjectUtils.isNotEmpty(eventParts.getEventWorkItem())) {
            eventPartsDto.setEventWorkItem(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventParts.getEventWorkItem()));
        }
        eventPartsDto.setPartNumber(eventParts.getPartNumber());
        eventPartsDto.setCreatedBy(eventParts.getCreatedBy());
        eventPartsDto.setCreatedDate(eventParts.getCreatedDate());
        eventPartsDto.setStatus(eventParts.getStatus());
        eventPartsDto.setIsDeleted(eventParts.getDeleted());
        eventPartsDto.setLastUpdatedBy(eventParts.getLastUpdatedBy());
        eventPartsDto.setSerialNumberOut(eventParts.getSerialNumberOut());
        eventPartsDto.setSerialNumberIn(eventParts.getSerialNumberIn());
        eventPartsDto.setMiscInfo(eventParts.getMiscInfo());
        eventPartsDto.setMetaTagCodeUuid(String.valueOf(eventParts.getMetaTagCodeUuid()));
        eventPartsDto.setLastUpdatedDate(eventParts.getLastUpdatedDate());
        eventPartsDto.setQuantity(eventParts.getQuantity());
        eventPartsDto.setPosition(eventParts.getPosition());
        eventPartsDto.setPartDescription(eventParts.getPartDescription());

        return eventPartsDto;
    }

    /**
     * Converting the EventPartsDto to EventParts
     * @param eventPartsDto
     * @return EventParts
     */
    public EventParts mapEventPartsDtoToEventParts(EventPartsDto eventPartsDto) {
        EventParts eventParts = new EventParts();
        eventParts.setEventWorkItem(validateAndGetEventWorkItem(eventPartsDto));
        eventParts.setPartDescription(eventPartsDto.getPartDescription());
        eventParts.setPartNumber(eventPartsDto.getPartNumber());
        eventParts.setCreatedBy(eventPartsDto.getCreatedBy());
        eventParts.setCreatedDate(eventPartsDto.getCreatedDate());
        eventParts.setStatus(StatusList.Active.name());
        eventParts.setDeleted(eventPartsDto.getIsDeleted());
        eventParts.setLastUpdatedBy(eventPartsDto.getLastUpdatedBy());
        eventParts.setSerialNumberOut(eventPartsDto.getSerialNumberOut());
        eventParts.setSerialNumberIn(eventPartsDto.getSerialNumberIn());
        eventParts.setMiscInfo(eventPartsDto.getMiscInfo());
        eventParts.setMetaTagCodeUuid(eventsUtils.getUuidFromString(eventPartsDto.getMetaTagCodeUuid()));
        eventParts.setLastUpdatedDate(eventPartsDto.getLastUpdatedDate());
        eventParts.setQuantity(eventPartsDto.getQuantity());
        eventParts.setPosition(eventPartsDto.getPosition());


        return eventParts;
    }

    public EventParts mapEventPartsDtoToEventParts(EventParts eventParts, EventPartsDto eventPartsDto) {
        eventParts.setPartDescription(eventPartsDto.getPartDescription());
        eventParts.setPartNumber(eventPartsDto.getPartNumber());
        eventParts.setStatus(StatusList.Active.name());
        eventParts.setLastUpdatedBy(eventPartsDto.getLastUpdatedBy());
        eventParts.setSerialNumberOut(eventPartsDto.getSerialNumberOut());
        eventParts.setSerialNumberIn(eventPartsDto.getSerialNumberIn());
        eventParts.setMiscInfo(eventPartsDto.getMiscInfo());
        eventParts.setMetaTagCodeUuid(eventsUtils.getUuidFromString(eventPartsDto.getMetaTagCodeUuid()));
        eventParts.setLastUpdatedDate(eventPartsDto.getLastUpdatedDate());
        eventParts.setQuantity(eventPartsDto.getQuantity());
        eventParts.setPosition(eventPartsDto.getPosition());
        return eventParts;
    }

    public EventWorkItem validateAndGetEventWorkItem(EventPartsDto eventPartsDto) {
        if(Objects.nonNull(eventPartsDto.getEventWorkItem())) {
            EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventsUtils.getUuidFromString(eventPartsDto.getEventWorkItem().getUuid()));
            if(Objects.nonNull(eventWorkItem)) {
                return eventWorkItem;
            }
            throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_AVAILABLE, eventPartsDto.getEventWorkItem().getUuid()));
        }
        throw new ResourceNotFoundException(EVENT_WORK_ITEM_MANDATORY);
    }
}
