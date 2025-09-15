package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.jpa.entity.*;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventCommentsRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.LTS_DATA;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.RELEASED_TYPE;


@Component
public class EventSupport {

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventCommentsRepository eventCommentsRepository;

    @Autowired
    private EventTypeSupport eventTypeSupport;

    /**
     * Map Event to EventDto
     *
     * @param event Event
     * @return EventDto
     */
    public EventDto mapEventToEventDto(Event event) {
        EventDto eventDto = EventDto.builder().build();
        eventDto.setUuid(getStringFromUuid(event.getUuid()));
        eventDto.setAssetUuid(getStringFromUuid(event.getAssetUuid()));
        if (Objects.nonNull(event.getEventType())) {
            eventDto.setEventType(eventTypeSupport.mapEventTypeToEventTypeDto(event.getEventType()));
        }
        eventDto.setEventDescription(event.getEventDescription());
        eventDto.setEventDate(event.getEventDate());
        eventDto.setEventLocation(event.getEventLocation());
        eventDto.setEventCloseDate(event.getEventCloseDate());
        eventDto.setReferenceUid(getStringFromUuid(event.getReferenceId()));
        eventDto.setEventWorkItemUid(event.getEventWorkItemId());
        eventDto.setStatus(event.getStatus());
        eventDto.setIsDeleted(event.getDeleted());
        eventDto.setCreatedBy(event.getCreatedBy());
        eventDto.setLastUpdatedBy(event.getLastUpdatedBy());
        eventDto.setCreatedDate(event.getCreatedDate());
        eventDto.setLastUpdatedDate(event.getLastUpdatedDate());
        eventDto.setSystemClosedDate(event.getSystemClosedDate());

        return eventDto;
    }

    /**
     * Get UUID from String
     *
     * @param uuid UUID
     * @return UUID
     */
    public UUID getUuidFromString(String uuid) {
        return StringUtils.isNotBlank(uuid) ? UUID.fromString(uuid) : null;
    }

    /**
     * Get String from UUID
     *
     * @param uuid UUID
     * @return String
     */
    public String getStringFromUuid(UUID uuid) {
        return Objects.nonNull(uuid) ? String.valueOf(uuid) : null;
    }

    public Page<EventUnitIdDto> buildEventUnitIdDto(Map<UUID, UnitInfoDto> unitIdMap, Page<Event> pageableEvents, Map<String, String> shopLocationNamesMap) {
        List<Event> events = pageableEvents.getContent();

        LinkedHashSet<EventUnitIdDto> collect = getEventUnitIdDtos(unitIdMap, events, true, shopLocationNamesMap);

        return new PageImpl<>(collect.stream().toList(), pageableEvents.getPageable(), pageableEvents.getTotalElements());
    }

    public LinkedHashSet<EventUnitIdDto> getEventUnitIdDtos(Map<UUID, UnitInfoDto> unitIdMap, Collection<Event> events, boolean closeOutFlag, Map<String, String> shopLocationNamesMap) {
        Map<Long, String> closeOutDescriptionMap = new HashMap<>();
        Map<Long, String> closeOutLocationMap= new HashMap<>();
        if(closeOutFlag) {
            getCloseOutMap(events.stream(), closeOutDescriptionMap, closeOutLocationMap, shopLocationNamesMap);
        }

        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(events.stream().map(Event::getEventWorkItemId).collect(Collectors.toSet()));
        /*Map<Long, EventWorkItem> eventWorkItemMap = eventWorkItems.stream().filter(eventWorkItem ->
                ObjectUtils.isNotEmpty(eventWorkItem.getEvent())).collect(Collectors.toMap(eventWorkItem ->
                eventWorkItem.getEvent().getEventId(), Function.identity()));*/

        Map<Long, EventWorkItem> workItemIdMap = eventWorkItems.stream().collect(Collectors.toMap(
                EventWorkItem::getEventWorkItemId, Function.identity()));

        //events.forEach(event -> {eventWorkItemMap.put());


        LinkedHashSet<EventUnitIdDto> collect = events.stream().map(event -> {
            EventUnitIdDto eventUnitIdDto = new EventUnitIdDto();
            eventUnitIdDto.setUnitInfo(unitIdMap.get(event.getAssetUuid()));
            eventUnitIdDto.setEvent(mapEventToEventDto(event));
            eventUnitIdDto.setCloseOutDescription(closeOutDescriptionMap.get(event.getEventWorkItemId()));
            eventUnitIdDto.setCloseOutLocation(closeOutLocationMap.get(event.getEventWorkItemId()));
            if(workItemIdMap.containsKey(event.getEventWorkItemId())) {
                EventWorkItem workItem = workItemIdMap.get(event.getEventWorkItemId());
                /*if((ObjectUtils.isEmpty(workItem.getDuplicateEventWorkItemId()) && StringUtils.equalsIgnoreCase(
                        event.getStatus(), StatusList.CLOSED.name()))) {
                    eventUnitIdDto.setShoppedFlag(false);
                } else if((ObjectUtils.isNotEmpty(workItem.getShoppingEvent()))) {
                    eventUnitIdDto.setShoppedFlag(true);
                }*/
                eventUnitIdDto.setShoppedFlag(false);
                boolean isShoppingEventEmpty = ObjectUtils.isEmpty(workItem.getShoppingEvent());
                String eventStatus = event.getStatus();
                String shoppingEventStatus = isShoppingEventEmpty ? null : workItem.getShoppingEvent().getStatus();

                if (!isShoppingEventEmpty && StringUtils.equalsIgnoreCase(shoppingEventStatus, StatusList.SHOPPED.name())
                        //&& ObjectUtils.isNotEmpty(workItem.getDuplicateEventWorkItemId())
                        && (StringUtils.equalsIgnoreCase(eventStatus, StatusList.OPEN.name()) ||
                        StringUtils.equalsIgnoreCase(eventStatus, StatusList.CLOSED.name()))) {
                    eventUnitIdDto.setShoppedFlag(true);
                }
            }

            return eventUnitIdDto;
        }).collect(Collectors.toCollection(LinkedHashSet::new));
        return collect;
    }

    private void getCloseOutMap(Stream<Event> eventsStream, Map<Long, String> closeOutDescriptionMap, Map<Long, String> closeOutLocationMap, Map<String, String> shopLocationNamesMap) {
        Set<Long> closedEventWorkItemIds = eventsStream.map(event -> {
            if (StringUtils.equals(StatusList.CLOSED.name(), event.getStatus())) {
                return event.getEventWorkItemId();
            }
            return null;
        }).collect(Collectors.toSet());
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(closedEventWorkItemIds);
        eventWorkItems.forEach(eventWorkItem -> {
            closeOutDescriptionMap.put(eventWorkItem.getEventWorkItemId(), eventWorkItem.getCloseoutDescription());
            if(StringUtils.isBlank(eventWorkItem.getCloseoutLocationOther())) {
                closeOutLocationMap.put(eventWorkItem.getEventWorkItemId(), shopLocationNamesMap.get(getStringFromUuid(
                        eventWorkItem.getCloseoutLocationUuid())));
            } else {
                closeOutLocationMap.put(eventWorkItem.getEventWorkItemId(), eventWorkItem.getCloseoutLocationOther());
            }
        });
    }

    /**
     * Map EventDto to Event
     *
     * @param eventDto  EventDTO
     * @param eventType EventType
     * @param status    String
     * @return Event
     */
    public Event mapEventDtoToEvent(EventDto eventDto, EventType eventType, String status) {
        Event event = new Event();
        event.setAssetUuid(getUuidFromString(eventDto.getAssetUuid()));
        event.setEventType(eventType);
        event.setEventDescription(eventDto.getEventDescription());
        event.setEventDate(eventDto.getEventDate());
        event.setEventLocation(eventDto.getEventLocation());
        event.setEventCloseDate(eventDto.getEventCloseDate());
        event.setReferenceId(getUuidFromString(eventDto.getReferenceUid()));
        event.setEventWorkItemId(eventDto.getEventWorkItemUid());
        event.setStatus(status);
        event.setDeleted(eventDto.getIsDeleted());
        event.setCreatedBy(eventDto.getCreatedBy());
        event.setLastUpdatedBy(eventDto.getLastUpdatedBy());
        event.setSystemClosedDate(eventDto.getSystemClosedDate());
        return event;
    }

    public Event mapEventDtoToEvent(EventDto eventDto) {
        Event event = new Event();
        event.setAssetUuid(getUuidFromString(eventDto.getAssetUuid()));
        event.setEventType(eventTypeSupport.validateAndGetEventType(eventDto));
        event.setEventDescription(eventDto.getEventDescription());
        event.setEventDate(eventDto.getEventDate());
        event.setEventLocation(eventDto.getEventLocation());
        event.setEventCloseDate(eventDto.getEventCloseDate());
        event.setReferenceId(getUuidFromString(eventDto.getReferenceUid()));
        event.setEventWorkItemId(eventDto.getEventWorkItemUid());
        event.setStatus(getStatus(eventDto.getEventCloseDate(), eventDto.getEventWorkItem().getCloseoutDate()));
        event.setDeleted(eventDto.getIsDeleted());
        event.setCreatedBy(eventDto.getCreatedBy());
        event.setLastUpdatedBy(eventDto.getLastUpdatedBy());
        event.setSystemClosedDate(eventDto.getSystemClosedDate());

        return event;
    }

    public void mapEventDtoToEvent(Event event, EventDto eventDto) {
        event.setAssetUuid(getUuidFromString(eventDto.getAssetUuid()));
        event.setEventType(eventTypeSupport.validateAndGetEventType(eventDto));
        event.setEventDescription(eventDto.getEventDescription());
        event.setEventDate(eventDto.getEventDate());
        event.setEventLocation(eventDto.getEventLocation());
        event.setEventCloseDate(eventDto.getEventCloseDate());
        event.setReferenceId(getUuidFromString(eventDto.getReferenceUid()));
        event.setEventWorkItemId(eventDto.getEventWorkItemUid());
        event.setStatus(getStatus(eventDto.getEventCloseDate(), eventDto.getEventWorkItem().getCloseoutDate()));
        event.setDeleted(eventDto.getIsDeleted());
        event.setCreatedBy(eventDto.getCreatedBy());
        event.setLastUpdatedBy(eventDto.getLastUpdatedBy());
        event.setSystemClosedDate(eventDto.getSystemClosedDate());
    }

    private String getStatus(Date eventCloseDate, Date closeoutDate) {

        String status = "";
        if (Objects.isNull(eventCloseDate) && Objects.isNull(closeoutDate)) {
            status = StatusList.OPEN.name();
        } else if (Objects.nonNull(eventCloseDate) && Objects.isNull(closeoutDate)) {
            status = StatusList.SHOPPED.name();
        } else if (Objects.nonNull(eventCloseDate) && Objects.nonNull(closeoutDate)) {
            status = StatusList.CLOSED.name();
        }

        return status;
    }

    public void createEventsForModification(EventDto eventDto, EventType modificationEventType,
                                            EventWorkItem modificationWorkItem, WorkItemType modificationWorkItemType,
                                            EventComments modificationComment) {
        Event initialEvent = mapEventDtoToEventForModification(eventDto, modificationEventType);
        initialEvent.setStatus(StatusList.InActive.name());
        Event event = eventRepository.save(initialEvent);

        modificationWorkItem.setEvent(event);
        modificationWorkItem.setWorkItemType(modificationWorkItemType);

        EventWorkItem eventWorkItem = eventWorkItemRepository.save(modificationWorkItem);

        // Updating event with work item
        event.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
        event.setStatus(StatusList.OPEN.name());
        eventRepository.save(event);

        modificationComment.setEventWorkItem(eventWorkItem);
        eventCommentsRepository.save(modificationComment);
    }

    private Event mapEventDtoToEventForModification(EventDto eventDto, EventType eventType) {
        Event event = new Event();
        event.setAssetUuid(getUuidFromString(eventDto.getAssetUuid()));
        event.setEventType(eventType);
        event.setEventDescription(eventDto.getEventDescription());
        event.setEventDate(eventDto.getEventDate());
        event.setEventLocation(eventDto.getEventLocation());
        event.setEventCloseDate(eventDto.getEventCloseDate());
        event.setReferenceId(getUuidFromString(eventDto.getReferenceUid()));
        event.setEventWorkItemId(eventDto.getEventWorkItemUid());
        event.setStatus(getStatus(eventDto.getEventCloseDate(), null));
        event.setDeleted(eventDto.getIsDeleted());
        event.setCreatedBy(eventDto.getCreatedBy());
        event.setLastUpdatedBy(eventDto.getLastUpdatedBy());
        event.setSystemClosedDate(eventDto.getSystemClosedDate());

        return event;
    }

    public Event updateEventsImport(EventImportDto eventImportDto, Event event) {
        //event.setEventType(eventTypeMap.get(eventImportDto.getEventTypeCode()));
        event.setEventDescription(eventImportDto.getFailureDescription());
        event.setEventDate(eventImportDto.getFailureDateTime());
        event.setEventLocation(eventImportDto.getFailureLocation());
        event.setEventCloseDate(eventImportDto.getReleaseDateTime());

        event.setDeleted(false);
        event.setCreatedBy(eventImportDto.getCreatedUserId());
        event.setLastUpdatedBy(eventImportDto.getReleaseUserId());
        event.setLastUpdatedDate(new Date());

        if (Objects.nonNull(eventImportDto.getReleaseDateTime()) && StringUtils.isNotBlank(eventImportDto
                .getRepairDescription()) && StringUtils.isNotBlank(eventImportDto.getRepairLocation())) {
            event.setStatus(StatusList.CLOSED.name());
        } else {
            event.setLastUpdatedBy(eventImportDto.getCreatedUserId());
            event.setStatus(StatusList.OPEN.name());
        }
        event.setXRefHistoryId(eventImportDto.getXRefHistoryId());

        return event;
    }

    public Event updateEventsImportForCPKC(EventImportDto eventImportDto, Event event) {

        if (Objects.nonNull(event.getEventCloseDate()) && StringUtils.isNotBlank(eventImportDto
                .getRepairDescription()) && StringUtils.isNotBlank(eventImportDto.getRepairLocation())) {
            event.setStatus(StatusList.CLOSED.name());
        } else {
            event.setStatus(StatusList.OPEN.name());
        }

        return event;
    }

    public Integer locationLookup(String shopLocationName) {
        switch (shopLocationName) {
            case "ALLIANCE NE":
                return 1;
            case "GLENDIVE MT":
                return 4;
            case "KANCITY MO":
                return 5;
            case "CHICAGO IL":
                return 3;
            case "BARSTOW CA":
                return 8;
            case "GUERNSEY WY":
                return 7;
            case "NORTHTOWNMN":
                return 9;
            case "INTERBAY WA":
                return 10;
            case "ABERDEEN SD":
                return 301;
            case "ALLIANCE TX":
                return 302;
            case "AMARILLO TX":
                return 303;
            case "BELEN NM":
                return 304;
            case "BURLINGTOIA":
                return 6;
            case "CICERO IL":
                return 11;
            case "DENVER CO":
                return 305;
            case "FTWORTH TX":
                return 307;
            case "GALESBURGIL":
                return 12;
            case "HAVRE MT":
                return 13;
            case "KANCITY KS":
                return 14;
            case "LINCOLN NE":
                return 15;
            case "MEMPHIS TN":
                return 310;
            case "SPOKANE WA":
                return 313;
            case "SPRINGFIEMO":
                return 312;
            case "TEMPLE TX":
                return 314;
            case "TULSA OK":
                return 315;
            case "TOPEKA KS":
                return 85;
            case "LOSANGELECA":
                return 2;
            case "DAYTON TX":
                return 306;
            case "GREFALLS MT":
                return 308;
            case "AMASYARD TX":
                return 303;
            case "CLOVIS NM":
                return 321;
            case "HOUSTON TX":
                return 317;
            case "LUBBOCK TX":
                return 322;
            case "NEWTON KS":
                return 324;
            case "NYARFTW TX":
                return 307;
            case "PASCO WA":
                return 318;
            case "PHOENIX AZ":
                return 311;
            case "RICHMOND CA":
                return 319;
            case "SILSBEE TX":
                return 323;
            default:
                return null;
        }
    }

    public EventHistoryDto buildEventHistory(Event event, Map<UUID, UnitInfoDto> unitInfoMap, Map<UUID, EventTypeParameters> paramMap, Boolean release) {
        EventHistoryDto eventHistory = new EventHistoryDto();
        eventHistory.setEventId(!release ? event.getEventId() : null);
        eventHistory.setCode(null);
        eventHistory.setFaultDataPack(null);
        eventHistory.setEventUuid(!release ? String.valueOf(event.getUuid()) : null);
        eventHistory.setUnit(Optional.ofNullable(unitInfoMap.get(event.getAssetUuid())).map(UnitInfoDto::getUnitId).orElse(null));
        eventHistory.setEventType(release ? RELEASED_TYPE : event.getEventType().getEventTypeCode());
        eventHistory.setEventDescription(event.getEventDescription());
        eventHistory.setEventDate(event.getEventDate());
        eventHistory.setEventCloseDate(event.getEventCloseDate());
        eventHistory.setEventLocation(event.getEventLocation());
        eventHistory.setSource(LTS_DATA);
        eventHistory.setEventWorkItemId(event.getEventWorkItemId());
        String color = Optional.ofNullable(paramMap.get(event.getEventType().getUuid()))
                .map(EventTypeParameters::getEventTypeValue)
                .orElse(null);
        eventHistory.setTextColor(color);
        eventHistory.setFontColor(color);
        eventHistory.setReleaseEvent(release);
        return eventHistory;
    }
}
