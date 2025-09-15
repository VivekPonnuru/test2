package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.common.dto.EventWorkItemDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import org.codehaus.plexus.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class EventWorkItemSupport {

    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    public EventWorkItemDto mapEventWorkItemToEventWorkItemDto(EventWorkItem eventWorkItem) {
        EventWorkItemDto eventWorkItemDto = new EventWorkItemDto();
        eventWorkItemDto.setUuid(eventsUtils.getStringFromUuid(eventWorkItem.getUuid()));
        if(Objects.nonNull(eventWorkItem.getWorkItemType())) {
            eventWorkItemDto.setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(eventWorkItem.getWorkItemType()));
        }
        if(Objects.nonNull(eventWorkItem.getShoppingEvent())) {
            eventWorkItemDto.setShoppingEvent(eventSupport.mapEventToEventDto(eventWorkItem.getShoppingEvent()));
        }
        if(Objects.nonNull(eventWorkItem.getEvent())) {
            eventWorkItemDto.setEvent(eventSupport.mapEventToEventDto(eventWorkItem.getEvent()));
        }
        eventWorkItemDto.setDuplicateEventWorkItemUid(eventWorkItem.getDuplicateEventWorkItemId());
        eventWorkItemDto.setWorkItemDescription(eventWorkItem.getWorkItemDescription());
        eventWorkItemDto.setWorkItemMetricUuid(eventsUtils.getStringFromUuid(eventWorkItem.getWorkItemMetricUuid()));
        eventWorkItemDto.setWorkItemDate(eventWorkItem.getWorkItemDate());
        eventWorkItemDto.setCloseoutDescription(eventWorkItem.getCloseoutDescription());
        eventWorkItemDto.setCloseoutLocationUuid(eventsUtils.getStringFromUuid(eventWorkItem.getCloseoutLocationUuid()));
        eventWorkItemDto.setCloseoutLocationOther(eventWorkItem.getCloseoutLocationOther());
        eventWorkItemDto.setCloseoutDate(eventWorkItem.getCloseoutDate());
        eventWorkItemDto.setReferenceUid(eventsUtils.getStringFromUuid(eventWorkItem.getReferenceId()));
        eventWorkItemDto.setStatus(eventWorkItem.getStatus());
        eventWorkItemDto.setIsDeleted(eventWorkItem.getDeleted());
        eventWorkItemDto.setCreatedBy(eventWorkItem.getCreatedBy());
        eventWorkItemDto.setLastUpdatedBy(eventWorkItem.getLastUpdatedBy());
        eventWorkItemDto.setCreatedDate(eventWorkItem.getCreatedDate());
        eventWorkItemDto.setLastUpdatedDate(eventWorkItem.getLastUpdatedDate());
        eventWorkItemDto.setClosedBy(eventWorkItem.getClosedBy());
        eventWorkItemDto.setSystemClosedDate(eventWorkItem.getSystemClosedDate());
        eventWorkItemDto.setEventWorkItemId(eventWorkItem.getEventWorkItemId());

        return eventWorkItemDto;
    }
    public Map<String, List<EventWorkItemDto>> mapWorkItemsByShoppingEvent(List<UUID> shoppingEventUuids) {
        return eventWorkItemRepository.findByShoppingEventUuidsOrderByEventDate(shoppingEventUuids,
                StatusList.InActive.name(), false).stream().map(
                eventWorkItem -> {
                    EventWorkItemDto eventWorkItemDto = mapEventWorkItemToEventWorkItemDto(eventWorkItem);
                    eventWorkItemDto.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
                    if(Objects.nonNull(eventWorkItem.getEvent())) {
                        eventWorkItemDto.setEvent(eventSupport.mapEventToEventDto(eventWorkItem.getEvent()));
                    }
                    return eventWorkItemDto;
                }).collect(Collectors.groupingBy(eventWorkItemDto -> eventWorkItemDto.getShoppingEvent().getUuid()));
    }


    public EventWorkItem mapEventWorkItemDtoToEventWorkItem(EventWorkItemDto eventWorkItemDto) {
        EventWorkItem eventWorkItem = new EventWorkItem();
        if(Objects.nonNull(eventWorkItemDto.getEvent())) {
            eventWorkItem.setEvent(eventRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getEvent().getUuid())));
            if(Objects.nonNull(eventWorkItemDto.getEvent().getEventType())) {
                eventWorkItem.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(
                        eventWorkItemDto.getEvent().getEventType().getWorkItemType().getUuid())));
            }
        }
        if(Objects.nonNull(eventWorkItemDto.getWorkItemType())) {
            eventWorkItem.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(
                    eventWorkItemDto.getWorkItemType().getUuid())));
        }
        if(Objects.nonNull(eventWorkItemDto.getShoppingEvent())) {
            eventWorkItem.setShoppingEvent(eventRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getShoppingEvent().getUuid())));
        }
//        eventWorkItem.setDuplicateEventWorkItemId(eventWorkItemDto.getDuplicateEventWorkItemUid());
        eventWorkItem.setWorkItemDescription(eventWorkItemDto.getWorkItemDescription());
        eventWorkItem.setWorkItemMetricUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getWorkItemMetricUuid()));
        eventWorkItem.setWorkItemDate(eventWorkItemDto.getWorkItemDate());
        eventWorkItem.setCloseoutDescription(eventWorkItemDto.getCloseoutDescription());
        eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getCloseoutLocationUuid()));
        eventWorkItem.setCloseoutLocationOther(eventWorkItemDto.getCloseoutLocationOther());
        eventWorkItem.setCloseoutDate(eventWorkItemDto.getCloseoutDate());
        eventWorkItem.setReferenceId(eventsUtils.getUuidFromString(eventWorkItemDto.getReferenceUid()));
        if(Objects.nonNull(eventWorkItemDto.getCloseoutDate())) {
            eventWorkItem.setStatus(StatusList.CLOSED.name());
        } else {
            eventWorkItem.setStatus(StatusList.OPEN.name());
        }

        eventWorkItem.setDeleted(eventWorkItemDto.getIsDeleted());
        eventWorkItem.setCreatedBy(eventWorkItemDto.getCreatedBy());
        eventWorkItem.setLastUpdatedBy(eventWorkItemDto.getLastUpdatedBy());
        eventWorkItem.setClosedBy(eventWorkItemDto.getClosedBy());
        eventWorkItem.setSystemClosedDate(eventWorkItemDto.getSystemClosedDate());

        return eventWorkItem;
    }

    public void mapEventWorkItemDtoToEventWorkItem(EventWorkItem eventWorkItem, EventWorkItemDto eventWorkItemDto) {
        if(Objects.nonNull(eventWorkItemDto.getWorkItemType())) {
            eventWorkItem.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getWorkItemType().getUuid())));
        }
        if(Objects.nonNull(eventWorkItemDto.getEvent())) {
            eventWorkItem.setEvent(eventRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getEvent().getUuid())));
        }
        if(Objects.nonNull(eventWorkItemDto.getShoppingEvent())) {
            eventWorkItem.setShoppingEvent(eventRepository.findByUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getShoppingEvent().getUuid())));
        }
//        eventWorkItem.setDuplicateEventWorkItemId(eventWorkItemDto.getDuplicateEventWorkItemUid());
        eventWorkItem.setWorkItemDescription(eventWorkItemDto.getWorkItemDescription());
        eventWorkItem.setWorkItemMetricUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getWorkItemMetricUuid()));
        eventWorkItem.setWorkItemDate(eventWorkItemDto.getWorkItemDate());
        eventWorkItem.setCloseoutDescription(eventWorkItemDto.getCloseoutDescription());
        eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(eventWorkItemDto.getCloseoutLocationUuid()));
        eventWorkItem.setCloseoutLocationOther(eventWorkItemDto.getCloseoutLocationOther());
        eventWorkItem.setCloseoutDate(eventWorkItemDto.getCloseoutDate());
        eventWorkItem.setReferenceId(eventsUtils.getUuidFromString(eventWorkItemDto.getReferenceUid()));
        if(!StringUtils.equals(eventWorkItem.getStatus(), StatusList.DEFERRED.name())) {
            if (Objects.nonNull(eventWorkItemDto.getCloseoutDate())) {
                eventWorkItem.setStatus(StatusList.CLOSED.name());
            } else {
                eventWorkItem.setStatus(StatusList.OPEN.name());
            }
        }
        eventWorkItem.setDeleted(eventWorkItemDto.getIsDeleted());
        eventWorkItem.setCreatedBy(eventWorkItemDto.getCreatedBy());
        eventWorkItem.setLastUpdatedBy(eventWorkItemDto.getLastUpdatedBy());
        eventWorkItem.setClosedBy(eventWorkItemDto.getClosedBy());
        eventWorkItem.setSystemClosedDate(eventWorkItemDto.getSystemClosedDate());
    }

    public EventWorkItem updateEventWorkItemImportForCpkc(EventImportDto eventImportDto, Event event, Map<String, String> shopLocationNamesMap, EventWorkItem eventWorkItem) {
        eventWorkItem.setCloseoutDescription(eventImportDto.getRepairDescription());
        if(shopLocationNamesMap.containsKey(eventImportDto.getRepairLocation())) {
            eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(shopLocationNamesMap.get(eventImportDto.getRepairLocation())));
        } else {
            eventWorkItem.setCloseoutLocationOther(eventImportDto.getRepairLocation());
        }
        eventWorkItem.setLastUpdatedDate(new Date());
        eventWorkItem.setStatus(event.getStatus());

        return eventWorkItem;
    }

    public EventWorkItem updateEventWorkItemImport(EventImportDto eventImportDto, Event event,
                                                   Map<String, String> shopLocationNamesMap,
                                                   Map<Integer, String> shopLocationMaintLocIdMap,
                                                   EventWorkItem eventWorkItem) {
        if(Objects.nonNull(event.getEventType())) {
            eventWorkItem.setWorkItemType(event.getEventType().getWorkItemType());
        }
        eventWorkItem.setWorkItemDescription(event.getEventDescription());
        eventWorkItem.setCloseoutDate(eventImportDto.getReleaseDateTime());
        eventWorkItem.setCloseoutDescription(eventImportDto.getRepairDescription());
        if(shopLocationNamesMap.containsKey(eventImportDto.getRepairLocation())) {
            eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(shopLocationNamesMap.get(eventImportDto.getRepairLocation())));
        } else if (StringUtils.isNotBlank(eventImportDto.getRepairLocation()) &&  Objects.nonNull(eventSupport.locationLookup(eventImportDto.getRepairLocation()))) {
            eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(shopLocationNamesMap.get(shopLocationMaintLocIdMap.get(eventSupport.locationLookup(eventImportDto.getRepairLocation())))));
        } else {
            eventWorkItem.setCloseoutLocationOther(eventImportDto.getRepairLocation());
        }

        eventWorkItem.setDeleted(false);
        eventWorkItem.setLastUpdatedBy(eventImportDto.getCreatedUserId());
        eventWorkItem.setLastUpdatedDate(event.getLastUpdatedDate());
        eventWorkItem.setClosedBy(eventImportDto.getReleaseUserId());

        eventWorkItem.setStatus(event.getStatus());

        return eventWorkItem;
    }

    public EventWorkItem mapEventWorkItemImport(EventImportDto eventImportDto, Event event, Map<String, String> shopLocationNamesMap, Map<Integer, String> shopLocationMaintLocIdMap) {
        EventWorkItem eventWorkItem = new EventWorkItem();

        if(Objects.nonNull(event.getEventType())) {
            eventWorkItem.setWorkItemType(event.getEventType().getWorkItemType());
        }
        eventWorkItem.setWorkItemDate(event.getEventDate());
        eventWorkItem.setWorkItemDescription(event.getEventDescription());
        eventWorkItem.setCloseoutDate(eventImportDto.getReleaseDateTime());
        eventWorkItem.setCloseoutDescription(eventImportDto.getRepairDescription());
        if(shopLocationNamesMap.containsKey(eventImportDto.getRepairLocation())) {
            eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(shopLocationNamesMap.get(eventImportDto.getRepairLocation())));
        } else if (StringUtils.isNotBlank(eventImportDto.getRepairLocation()) && Objects.nonNull(eventSupport.locationLookup(eventImportDto.getRepairLocation()))) {
            eventWorkItem.setCloseoutLocationUuid(eventsUtils.getUuidFromString(shopLocationNamesMap.get(shopLocationMaintLocIdMap.get(eventSupport.locationLookup(eventImportDto.getRepairLocation())))));
        } else {
            eventWorkItem.setCloseoutLocationOther(eventImportDto.getRepairLocation());
        }

        eventWorkItem.setDeleted(false);
        eventWorkItem.setCreatedBy(eventImportDto.getCreatedUserId());
        eventWorkItem.setCreatedDate(event.getCreatedDate());
        eventWorkItem.setLastUpdatedBy(eventImportDto.getCreatedUserId());
        eventWorkItem.setClosedBy(eventImportDto.getReleaseUserId());
        eventWorkItem.setLastUpdatedDate(event.getCreatedDate());

        eventWorkItem.setStatus(event.getStatus());
        eventWorkItem.setEvent(event);

        return eventWorkItem;
    }

    public EventWorkItem mapEventWorkItemForTurnoverComments(EventWorkItem eventWorkItem, String workItemDescription) {
        EventWorkItem newEventWorkItem = new EventWorkItem();
        if(Objects.nonNull(eventWorkItem.getWorkItemType())) {
            newEventWorkItem.setWorkItemType(eventWorkItem.getWorkItemType());
        }
        if(Objects.nonNull(eventWorkItem.getShoppingEvent())) {
            newEventWorkItem.setShoppingEvent(eventWorkItem.getShoppingEvent());
        }
        newEventWorkItem.setEvent(eventWorkItem.getEvent());
//        newEventWorkItem.setDuplicateEventWorkItemId(eventWorkItem.getDuplicateEventWorkItemId());
        newEventWorkItem.setWorkItemDescription(workItemDescription);
        newEventWorkItem.setWorkItemMetricUuid(eventWorkItem.getWorkItemMetricUuid());
        newEventWorkItem.setWorkItemDate(eventWorkItem.getWorkItemDate());
        newEventWorkItem.setCloseoutDescription(eventWorkItem.getCloseoutDescription());
        newEventWorkItem.setCloseoutLocationUuid(eventWorkItem.getCloseoutLocationUuid());
        newEventWorkItem.setCloseoutLocationOther(eventWorkItem.getCloseoutLocationOther());
        newEventWorkItem.setCloseoutDate(eventWorkItem.getCloseoutDate());
        newEventWorkItem.setReferenceId(eventWorkItem.getReferenceId());
        newEventWorkItem.setStatus(StatusList.OPEN.name());
        newEventWorkItem.setDeleted(eventWorkItem.getDeleted());
        newEventWorkItem.setCreatedBy(eventWorkItem.getCreatedBy());
        newEventWorkItem.setLastUpdatedBy(eventWorkItem.getLastUpdatedBy());
        newEventWorkItem.setCreatedDate(eventWorkItem.getCreatedDate());
        newEventWorkItem.setLastUpdatedDate(eventWorkItem.getLastUpdatedDate());
        newEventWorkItem.setClosedBy(eventWorkItem.getClosedBy());
        newEventWorkItem.setSystemClosedDate(eventWorkItem.getSystemClosedDate());

        return newEventWorkItem;
    }
}
