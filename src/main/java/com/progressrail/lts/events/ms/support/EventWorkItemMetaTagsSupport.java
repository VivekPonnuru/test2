package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventWorkItemMetaTagsDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemMetaTags;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
public class EventWorkItemMetaTagsSupport {

    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventWorkItemSupport eventWorkItemSupport;

    public EventWorkItemMetaTagsDto mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(EventWorkItemMetaTags eventWorkItemMetaTags) {
        EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto = EventWorkItemMetaTagsDto.builder().build();
        eventWorkItemMetaTagsDto.setUuid(String.valueOf(eventWorkItemMetaTags.getUuid()));
        if(Objects.nonNull(eventWorkItemMetaTags.getEventWorkItem())) {
            eventWorkItemMetaTagsDto.setEventWorkItem(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemMetaTags.getEventWorkItem()));
        }

        eventWorkItemMetaTagsDto.setMetaDate(eventWorkItemMetaTags.getMetaDate());
        eventWorkItemMetaTagsDto.setMetaTagText(eventWorkItemMetaTags.getMetaTagText());
        eventWorkItemMetaTagsDto.setMetaTagCodeUuid(String.valueOf(eventWorkItemMetaTags.getMetaTagCodeUuid()));
        eventWorkItemMetaTagsDto.setStatus(eventWorkItemMetaTags.getStatus());
        eventWorkItemMetaTagsDto.setIsDeleted(eventWorkItemMetaTags.getDeleted());
        eventWorkItemMetaTagsDto.setCreatedBy(eventWorkItemMetaTags.getCreatedBy());
        eventWorkItemMetaTagsDto.setLastUpdatedBy(eventWorkItemMetaTags.getLastUpdatedBy());
        eventWorkItemMetaTagsDto.setCreatedDate(eventWorkItemMetaTags.getCreatedDate());
        eventWorkItemMetaTagsDto.setLastUpdatedDate(eventWorkItemMetaTags.getLastUpdatedDate());

        return eventWorkItemMetaTagsDto;
    }

    public EventWorkItemMetaTags mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTags(EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        EventWorkItemMetaTags eventWorkItemMetaTags = new EventWorkItemMetaTags();
        if(Objects.nonNull(eventWorkItemMetaTagsDto.getEventWorkItem())) {
            eventWorkItemMetaTags.setEventWorkItem(eventWorkItemRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid())));
        }

        if(Objects.nonNull(eventWorkItemMetaTagsDto.getMetaDate())) {
            eventWorkItemMetaTags.setMetaDate(eventWorkItemMetaTagsDto.getMetaDate());
        }
        eventWorkItemMetaTags.setMetaTagText(eventWorkItemMetaTagsDto.getMetaTagText());
        eventWorkItemMetaTags.setMetaTagCodeUuid(eventsUtils.getUuidFromString(eventWorkItemMetaTagsDto.getMetaTagCodeUuid()));
        eventWorkItemMetaTags.setStatus(StatusList.Active.name());
        eventWorkItemMetaTags.setDeleted(eventWorkItemMetaTagsDto.getIsDeleted());
        eventWorkItemMetaTags.setCreatedBy(eventWorkItemMetaTagsDto.getCreatedBy());
        eventWorkItemMetaTags.setLastUpdatedBy(eventWorkItemMetaTagsDto.getLastUpdatedBy());

        return eventWorkItemMetaTags;
    }

    public EventWorkItemMetaTags mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTagsV2(EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto, Map<String, EventWorkItem> eventWorkItemMap) {
        EventWorkItemMetaTags eventWorkItemMetaTags = new EventWorkItemMetaTags();
        if (eventWorkItemMap.containsKey(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid())) {
            eventWorkItemMetaTags.setEventWorkItem(eventWorkItemMap.get(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid()));
        } else {
            eventWorkItemMetaTags.setEventWorkItem(eventWorkItemRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid())));
        }

        if(Objects.nonNull(eventWorkItemMetaTagsDto.getMetaDate())) {
            eventWorkItemMetaTags.setMetaDate(eventWorkItemMetaTagsDto.getMetaDate());
        }
        eventWorkItemMetaTags.setMetaTagText(eventWorkItemMetaTagsDto.getMetaTagText());
        eventWorkItemMetaTags.setMetaTagCodeUuid(eventsUtils.getUuidFromString(eventWorkItemMetaTagsDto.getMetaTagCodeUuid()));
        eventWorkItemMetaTags.setStatus(StatusList.Active.name());
        eventWorkItemMetaTags.setDeleted(eventWorkItemMetaTagsDto.getIsDeleted());
        eventWorkItemMetaTags.setCreatedBy(eventWorkItemMetaTagsDto.getCreatedBy());
        eventWorkItemMetaTags.setLastUpdatedBy(eventWorkItemMetaTagsDto.getLastUpdatedBy());

        return eventWorkItemMetaTags;
    }

    public void mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTags(EventWorkItemMetaTags eventWorkItemMetaTags, EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        if(Objects.nonNull(eventWorkItemMetaTagsDto.getEventWorkItem())) {
            eventWorkItemMetaTags.setEventWorkItem(eventWorkItemRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid())));
        }

        if(Objects.nonNull(eventWorkItemMetaTagsDto.getMetaDate())) {
            eventWorkItemMetaTags.setMetaDate(eventWorkItemMetaTagsDto.getMetaDate());
        }
        eventWorkItemMetaTags.setMetaTagText(eventWorkItemMetaTagsDto.getMetaTagText());
        eventWorkItemMetaTags.setMetaTagCodeUuid(eventsUtils.getUuidFromString(eventWorkItemMetaTagsDto.getMetaTagCodeUuid()));
        eventWorkItemMetaTags.setDeleted(eventWorkItemMetaTagsDto.getIsDeleted());
        eventWorkItemMetaTags.setCreatedBy(eventWorkItemMetaTagsDto.getCreatedBy());
        eventWorkItemMetaTags.setLastUpdatedBy(eventWorkItemMetaTagsDto.getLastUpdatedBy());
    }
}
