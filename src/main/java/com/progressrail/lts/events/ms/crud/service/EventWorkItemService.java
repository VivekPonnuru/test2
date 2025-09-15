package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.jpa.entity.*;
import com.progressrail.lts.events.ms.crud.jpa.repository.*;
import com.progressrail.lts.events.ms.crud.service.exception.ApplicationException;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import com.progressrail.lts.events.ms.support.*;
import com.progressrail.lts.masterdata.common.dto.MetaTagCodeDto;
import com.progressrail.lts.masterdata.common.dto.SelectedMetaTagCodesResponseDto;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Service
public class EventWorkItemService {

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventWorkItemMetaTagsRepository eventWorkItemMetaTagsRepository;

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private WorkItemTypeParametersRepository workItemTypeParametersRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventWorkItemMetaTagsService eventWorkItemMetaTagsService;

    @Autowired
    private EventWorkItemSupport eventWorkItemSupport;

    @Autowired
    private EventWorkItemMetaTagsSupport eventWorkItemMetaTagsSupport;

    @Autowired
    private MetaTagCodeSupport metaTagCodeSupport;

    @Autowired
    private EventPartsService eventPartsService;

    @Autowired
    private EventCommentsService eventCommentsService;

    @Autowired
    private WorkItemTypeParametersService workItemTypeParametersService;

    public List<EventWorkItemDto> getAll() {
        List<EventWorkItemDto> eventWorkItemDtos = new ArrayList<>();
        eventWorkItemRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> eventWorkItemDtos.add(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(x)));

        return eventWorkItemDtos;
    }

    public EventWorkItemDto getByUuid(@NonNull final String uuid) {
        return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public EventWorkItemDto createEventWorkItem(final EventWorkItemDto eventWorkItemDto) {
        return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemRepository.save(eventWorkItemSupport
                .mapEventWorkItemDtoToEventWorkItem(eventWorkItemDto)));
    }

    public EventWorkItemDto updateByUuid(@NonNull final String uuid, EventWorkItemDto eventWorkItemDto) {
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(eventWorkItem, eventWorkItemDto);

        return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemRepository.save(eventWorkItem));
    }


    public List<EventWorkItemDto> getEventsByShoppingEventUid(UUID shoppingEventUuid) {
        return eventWorkItemRepository.findByShoppingEventUuidAndStatusIsNotAndDeletedOrderByEventDate(shoppingEventUuid,
                StatusList.InActive.name(), false).stream().map(
                eventWorkItem -> {
                    EventWorkItemDto eventWorkItemDto = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItem);
                    eventWorkItemDto.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
                    if (Objects.nonNull(eventWorkItem.getEvent())) {
                        eventWorkItemDto.setEvent(eventSupport.mapEventToEventDto(eventWorkItem.getEvent()));
                    }
                    return eventWorkItemDto;
                }).collect(Collectors.toList());
    }

    /**
     * Get EventWorkItem And MetaTags By ShoppingEvent
     *
     * @param shoppingEventUuid ShoppingEventUUID
     * @return List of EventWorkItemAndMetaTagsDto
     */
    public List<EventWorkItemAndMetaTagsDto> getEventWorkItemAndMetaTagsByShoppingEvent(UUID shoppingEventUuid) {

        List<EventWorkItemAndMetaTagsDto> eventWorkItemAndMetaTagsList = new ArrayList<>();

        // Fetch EventWorkItem
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEventUuidAndStatusIsNotAndDeletedOrderByEventDate(shoppingEventUuid,
                StatusList.InActive.name(), false);

        Map<Long, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap = eventWorkItemMetaTagsRepository
                .findAllByEventWorkItemInAndStatusEqualsAndDeleted(eventWorkItems, StatusList.Active.name(), false).stream().collect(Collectors.groupingBy(
                        eventWorkItemMetaTags -> eventWorkItemMetaTags.getEventWorkItem().getEventWorkItemId()));
        eventWorkItems.forEach(eventWorkItem -> eventWorkItemAndMetaTagsList.add(prepareEventWorkItemAndMetaTagsDto(eventWorkItem, eventWorkItemMetaTagsMap)));

        return eventWorkItemAndMetaTagsList;
    }

    /**
     * Prepare EventWorkItemAndMetaTagsDto
     *
     * @param eventWorkItem eventWorkItem
     * @return EventWorkItemAndMetaTagsDto
     */
    private EventWorkItemAndMetaTagsDto prepareEventWorkItemAndMetaTagsDto(EventWorkItem eventWorkItem, Map<Long, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap) {
        EventWorkItemAndMetaTagsDto eventWorkItemAndMetaTagsDto = new EventWorkItemAndMetaTagsDto();
        eventWorkItemAndMetaTagsDto.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
        // Fetch EventWorkItemMetaTags
        List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsMap.get(eventWorkItem.getEventWorkItemId());//eventWorkItemMetaTagsRepository.findByEventWorkItem_UuidEquals(eventWorkItem.getUuid());
        if (CollectionUtils.isNotEmpty(eventWorkItemMetaTags)) {
            // Convert EventWorkItemMetaTags to EventWorkItemMetaTagsDto
            List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList = eventWorkItemMetaTags.stream()
                    .map(workItemMetaTag -> eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(workItemMetaTag)).toList();
            eventWorkItemAndMetaTagsDto.setEventWorkItemMetaTags(eventWorkItemMetaTagsDtoList);
        } else {
            eventWorkItemAndMetaTagsDto.setEventWorkItemMetaTags(Collections.emptyList());
        }
        return eventWorkItemAndMetaTagsDto;
    }

    public List<EventWorkItemDto> getEventsByShoppingEventUid(String unitId) {

        Event event = eventsSupport.fetchEventByUnitId(unitId);
        List<EventWorkItem> eventWorkItems = eventsSupport.fetchShoppingEventWorkItemsByUnitId(event);
        List<EventWorkItemDto> eventWorkItemDtoList = eventWorkItems.stream()
                .map(eventWorkItem -> eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItem)).collect(Collectors.toList());

        return eventWorkItemDtoList;
    }


    /**
     * Update EventWorkItem
     *
     * @param eventWorkItemDto EventWorkItemDto
     * @param metaTagCodeUuId  MetaTagCodeUuid
     * @param metaTagText      MetaTagText
     * @return Updated EventWorkItemDto
     */
    public EventWorkItemDto updateEventWorkItem(EventWorkItemDto eventWorkItemDto, String metaTagCodeUuId, String metaTagText, String updatedBy) {

        // Get EventWorkItem using UUID
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(eventWorkItemDto.getUuid()));

        // Updated EventWorkItem
        EventWorkItem updatedEventWorkItem = updateEventWorkItem(eventWorkItem, eventWorkItemDto);

        // Save EventWorkItemMetaTag
        eventWorkItemMetaTagsRepository.save(metaTagCodeSupport.prepareEventWorkItemMetaTags(updatedEventWorkItem, metaTagCodeUuId, metaTagText, updatedBy));

        // Return updated EventWorkItem
        return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(updatedEventWorkItem);
    }

    /**
     * Update EventWorkItem
     *
     * @param eventWorkItem    EventWorkItem
     * @param eventWorkItemDto EventWorkItemDTO
     * @return Updated EventWorkItem
     */
    private EventWorkItem updateEventWorkItem(EventWorkItem eventWorkItem, EventWorkItemDto eventWorkItemDto) {
        // Map EventWorkItemDto to EventWorkItem
        eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(eventWorkItem, eventWorkItemDto);

        // Update EventWorkItem
        return eventWorkItemRepository.save(eventWorkItem);
    }

    public EventWorkItemDto deleteByUuid(@NonNull final String uuid) {
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventWorkItem.setDeleted(true);
        eventWorkItem.setStatus(StatusList.InActive.name());
        return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemRepository.save(eventWorkItem));
    }

    public List<EventWorkItemDto> getAllEventWorkItemsForEvent(UUID eventUuid) {
        List<EventWorkItemDto> eventWorkItemDtos = new ArrayList<>();
        eventWorkItemRepository.findAllByEvent_UuidAndStatusNotAndDeletedNot(eventUuid, StatusList.InActive.name(), Boolean.TRUE).forEach(eventWorkItem -> eventWorkItemDtos.add(eventWorkItemSupport
                .mapEventWorkItemToEventWorkItemDto(eventWorkItem)));

        return eventWorkItemDtos;
    }

    public EventWorkItemDto getEventWorkItemByEventWorkItemUid(Long eventWorkItemUid) {
        return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemRepository.findById(eventWorkItemUid).get());
    }

    /* Remove
     *  */

    /**
     * Create WorkItem for Shop Unit
     *
     * @param assetUid        Asset UID
     * @param eventUid        Event UID
     * @param workItemTypeUid WorkItemType UID
     * @return List of EventWorkItemDto
     *//*
    public List<EventWorkItemDto> createWorkItemForShopUnit(String assetUid, String eventUid, String workItemTypeUid) {

        List<EventWorkItemDto> eventWorkItemDtoList = new ArrayList<>();

        // Fetch WorkItemType
        WorkItemType workItemType = workItemTypeRepository.findByUuid(eventSupport.getUuidFromString(workItemTypeUid));

        if (Objects.isNull(workItemType)) {
            throw new ResourceNotFoundException(String.format(WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_UID, workItemTypeUid));
        }

        // WorkItemTypeParameters
        WorkItemTypeParameters workItemTypeParameter = workItemTypeParametersRepository
                .findByWorkItemTypeAndWorkItemTypeParameter(workItemType, WORK_ITEM_TYPE_PARAMETER_SHOPPING_TASK_UID);

        // Fetch event by eventUId, assetUId
        Event event = eventRepository.findByUuidAndAssetUuid(eventSupport.getUuidFromString(eventUid), eventSupport
                .getUuidFromString(assetUid));
        if (Objects.isNull(event)) {
            throw new ResourceNotFoundException(String.format(EVENT_BY_EVENT_UID_ASSET_UID_IS_NOT_AVAILABLE, eventUid, assetUid));
        }

        // Check if WorkItemCode is SD or HL
        if (StringUtils.equals(workItemType.getCreateDuringShopping(), CreateDuringShopping.AddEventWI.name())
                && Objects.nonNull(workItemTypeParameter) && StringUtils.isNotBlank(workItemTypeParameter.getWorkItemTypeValue())) {

            // Convert Event to EventDto
            EventDto eventDto = eventSupport.mapEventToEventDto(event);

            // Fetch EventType by WorkItemType
            EventType eventType = eventTypeRepository.findByUuid(eventSupport.getUuidFromString(workItemTypeParameter.getWorkItemTypeValue()));

            // Convert EventDto to Event, Create new event
            eventRepository.save(eventSupport.mapEventDtoToEvent(eventDto, eventType, StatusList.OPEN.name()));

            // Create new EventWorkItem
            EventWorkItem newEventWorkItem = createNewEventWorkItem(event.getEventWorkItemId(), workItemType);

            // Add EventWorkItem to EventWorkItemDtoList
            eventWorkItemDtoList.add(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(newEventWorkItem));

        } // Check if WorkItemCode is ST or IN
        else if (StringUtils.equals(workItemType.getCreateDuringShopping(), CreateDuringShopping.AddWI.name())
                && Objects.nonNull(workItemTypeParameter) && StringUtils.isBlank(workItemTypeParameter.getWorkItemTypeValue())) {
            // Create new EventWorkItem
            EventWorkItem newEventWorkItem = createNewEventWorkItem(event.getEventWorkItemId(), workItemType);

            // Add EventWorkItem to EventWorkItemDtoList
            eventWorkItemDtoList.add(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(newEventWorkItem));

        } // Check if WorkItemCode is Mod, PC, SI
        else if (StringUtils.equals(workItemType.getCreateDuringShopping(), CreateDuringShopping.SelectEvent.name())) {
            List<Event> eventList = new ArrayList<>();
            // Fetch Modifications by Status OPEN
            List<Modification> modifications = modificationRepository.findByStatus(StatusList.OPEN.name());
            if (CollectionUtils.isNotEmpty(modifications)) {
                modifications.forEach(modification -> {
                    // Fetch event by AssetUId, ReferenceUId (Modification UID)
                    List<Event> events = eventRepository.findByAssetUuidAndReferenceId(eventSupport.getUuidFromString(
                            assetUid), modification.getUuid());
                    if (CollectionUtils.isNotEmpty(events)) {
                        eventList.addAll(events);
                    }
                });

                if (CollectionUtils.isNotEmpty(eventList)) {
                    eventList.forEach(eventForWI -> {

                        // Fetch EventWorkItem by Event
                        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByEvent(eventForWI);
                        if (CollectionUtils.isNotEmpty(eventWorkItems)) {
                            eventWorkItems.forEach(eventWorkItem -> {

                                // Set Shopping WorkItem
                               eventWorkItem.setWorkItemType(workItemType);

                               // Save WorkItem
                                EventWorkItem updatedWorkItem = eventWorkItemRepository.save(eventWorkItem);

                                // Add EventWorkItem to EventWorkItemDtoList
                                eventWorkItemDtoList.add(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(updatedWorkItem));
                            });
                        }
                    });
                }
            }
        }

        return eventWorkItemDtoList;
    }*/
    public EventWorkItemDto editWorkItemForShopUnit(UpdateEventWorkItemShopDto updateEventWorkItemShopDto) {
        EventWorkItem existingWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(
                updateEventWorkItemShopDto.getEventWorkItem().getUuid()));
        if (Objects.nonNull(existingWorkItem)) {
            boolean deferredFlag = StringUtils.equalsIgnoreCase(existingWorkItem.getStatus(), StatusList.DEFERRED.name());

            //Map workItem to existing workItem and update
            eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(existingWorkItem, updateEventWorkItemShopDto.getEventWorkItem());

            if (deferredFlag) {
                existingWorkItem.setStatus(StatusList.DEFERRED.name());
            }

            if (Objects.nonNull(updateEventWorkItemShopDto.getEventWorkItem().getCloseoutDate()) && !StringUtils.equals(
                    existingWorkItem.getStatus(), StatusList.DEFERRED.name())) {
                existingWorkItem.setStatus(StatusList.CLOSED.name());
            }

            // Fetch deferred MetaTagCodeIds
            /*List<String> deferredMetaTagCodesUuids = eventsSupport.getMetaTagCodeUuid(META_TAG_CODE_DEFERRED)
                    .stream().map(code -> eventSupport.getStringFromUuid(code)).collect(Collectors.toList());*/
            List<String> deferredMetaTagCodesUuids = workItemTypeParametersRepository
                    .findByWorkItemTypeParameterEqualsAndStatusEqualsAndDeleted(DEFERRED_WORK_ITEM_TYPE_PARAMETER,
                            StatusList.Active.name(), false).stream().map(WorkItemTypeParameters::getWorkItemTypeValue)
                    .collect(Collectors.toList());


            //Check if meta tags contains deferred, set status to DEFERRED
            if (CollectionUtils.isNotEmpty(deferredMetaTagCodesUuids) && CollectionUtils.isNotEmpty(
                    updateEventWorkItemShopDto.getEventWorkItemMetaTags())) {
                List<String> metaTagCodeUuids = updateEventWorkItemShopDto.getEventWorkItemMetaTags().stream().map(
                        EventWorkItemMetaTagsDto::getMetaTagCodeUuid).collect(Collectors.toList());

                if (metaTagCodeUuids.stream().anyMatch(deferredMetaTagCodesUuids::contains)) {
                    existingWorkItem.setCloseoutDate(new Date());
                    existingWorkItem.setStatus(StatusList.DEFERRED.name());
                }
            }

            EventWorkItemDto savedWorkItem = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(
                    eventWorkItemRepository.save(existingWorkItem));

            // delete meta tags
            metaTagCodeSupport.deleteExistingMetaTagCodes(updateEventWorkItemShopDto.getDeletedMetaTagCodes(),
                    existingWorkItem.getUuid(), updateEventWorkItemShopDto.getEventWorkItem().getLastUpdatedBy());

            //create event work item meta tags
            if (CollectionUtils.isNotEmpty(updateEventWorkItemShopDto.getEventWorkItemMetaTags())) {
                updateEventWorkItemShopDto.getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> eventWorkItemMetaTagsDto
                        .setEventWorkItem(savedWorkItem));
                eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(updateEventWorkItemShopDto.getEventWorkItemMetaTags());
            }

            return savedWorkItem;
        } else {
            throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_AVAILABLE,
                    updateEventWorkItemShopDto.getEventWorkItem().getUuid()));
        }
    }

    public EventWorkItemDto editWorkItemForShopUnitV2(UpdateEventWorkItemShopDtoV2 updateEventWorkItemShopDto) {
        EventWorkItem existingWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(
                updateEventWorkItemShopDto.getEventWorkItem().getUuid()));
        if (Objects.nonNull(existingWorkItem)) {

            Set<EventWorkItem> finalEventWorkItems = new HashSet<>();
            Set<EventWorkItem> childWorkItems = eventWorkItemRepository.findAllByDuplicateEventWorkItemIdEqualsAndStatusIsNotAndDeleted(
                    existingWorkItem.getEventWorkItemId(), StatusList.InActive.name(), false);
            finalEventWorkItems.addAll(childWorkItems);


            //Map workItem to existing workItem and update
            eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(existingWorkItem, updateEventWorkItemShopDto.getEventWorkItem());

            finalEventWorkItems.add(existingWorkItem);

            Set<UUID> workItemUuids = finalEventWorkItems.stream().map(EventWorkItem::getUuid).collect(Collectors.toSet());


            // Fetch deferred MetaTagCodeIds
            List<String> deferredMetaTagCodesUuids = workItemTypeParametersRepository
                    .findByWorkItemTypeParameterEqualsAndStatusEqualsAndDeleted(DEFERRED_WORK_ITEM_TYPE_PARAMETER,
                            StatusList.Active.name(), false).stream().map(WorkItemTypeParameters::getWorkItemTypeValue)
                    .collect(Collectors.toList());


            if (CollectionUtils.isNotEmpty(updateEventWorkItemShopDto.getEventWorkItemMetaTags())) {

                //Fetch WorkItems
                Map<String, EventWorkItem> eventWorkItemMap = finalEventWorkItems.stream().collect(Collectors.toMap(
                        eventWorkItem -> eventWorkItem.getUuid().toString(), Function.identity()));

                /*//create event work item meta tags
                updateEventWorkItemShopDto.getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> {
                    if(ObjectUtils.isNotEmpty(eventWorkItemMetaTagsDto.getEventWorkItem())) {
                        if (!eventWorkItemMap.containsKey(eventSupport.getUuidFromString(
                                eventWorkItemMetaTagsDto.getEventWorkItem().getUuid()))) {
                            EventWorkItemDto eventWorkItemDto = new EventWorkItemDto();
                            eventWorkItemDto.setUuid(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid());
                            eventWorkItemMetaTagsDto.setEventWorkItem(eventWorkItemDto);
                        }
                    }
                });*/
                eventWorkItemMetaTagsService.createEventWorkItemMetaTagsListV2(updateEventWorkItemShopDto.getEventWorkItemMetaTags(), eventWorkItemMap);
            }

            // delete meta tags
            metaTagCodeSupport.deleteExistingMetaTagCodesV2(updateEventWorkItemShopDto.getDeletedMetaTagCodes(),
                    workItemUuids, updateEventWorkItemShopDto.getEventWorkItem().getLastUpdatedBy(), existingWorkItem.getUuid());

            Map<Long, EventWorkItem> eventWorkItemMap = updateStatusForWorkItemInShopping(deferredMetaTagCodesUuids,
                    updateEventWorkItemShopDto.getEventWorkItem().getLastUpdatedBy(), updateEventWorkItemShopDto
                            .getEventWorkItem().getCloseoutDate(), finalEventWorkItems, existingWorkItem);

            return eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItemMap.get(existingWorkItem.getEventWorkItemId()));
        } else {
            throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_AVAILABLE,
                    updateEventWorkItemShopDto.getEventWorkItem().getUuid()));
        }
    }

    private Map<Long, EventWorkItem> updateStatusForWorkItemInShopping(List<String> deferredMetaTagCodesUuids,
                                                                       String updatedBy, Date closeOutDate, Set<EventWorkItem> eventWorkItems, EventWorkItem parentWorkItem) {
        List<EventWorkItem> updatedEventWorkItems = new ArrayList<>();
        Map<Long, EventWorkItem> eventWorkItemMap = eventWorkItems.stream().collect(Collectors.toMap(EventWorkItem::getEventWorkItemId, Function.identity()));
        Set<EventWorkItemMetaTags> eventWorkItemMetaTagsSet = eventWorkItemMetaTagsRepository.findAllByEventWorkItem_EventWorkItemIdInAndStatusEquals(
                eventWorkItemMap.keySet(), StatusList.Active.name());

        Map<Long, List<String>> ewmtMap = eventWorkItemMetaTagsSet.stream().collect(Collectors
                .groupingBy(ewmt -> ewmt.getEventWorkItem().getEventWorkItemId(), Collectors
                        .mapping(item -> eventSupport.getStringFromUuid(item
                                .getMetaTagCodeUuid()), Collectors.toList())));

        eventWorkItemMap.keySet().forEach(key -> {
            EventWorkItem workItem = eventWorkItemMap.get(key);

            if (ewmtMap.containsKey(key)) {
                if (ewmtMap.get(key).stream().anyMatch(deferredMetaTagCodesUuids::contains)) {
                    /*if (!StringUtils.equalsIgnoreCase(
                            workItem.getStatus(), StatusList.DEFERRED.name())) { // Second check is to not update the close out date in updating a deferred work item

                        //workItem.setCloseoutDate(new Date());
                        workItem.setStatus(StatusList.DEFERRED.name());
                        workItem.setLastUpdatedBy(updatedBy);
                        //workItem.setClosedBy(updatedBy);
                        workItem.setLastUpdatedDate(new Date());

                        updatedEventWorkItems.add(workItem);
                    } else {*/
                    workItem.setStatus(StatusList.DEFERRED.name());
                    workItem.setLastUpdatedBy(updatedBy);
                    workItem.setLastUpdatedDate(new Date());
                    if (Objects.nonNull(closeOutDate)) {
                        workItem.setCloseoutDate(closeOutDate);
                        workItem.setLastUpdatedDate(new Date());
                        workItem.setClosedBy(updatedBy);
                        workItem.setCloseoutDescription(parentWorkItem.getCloseoutDescription());
                        workItem.setCloseoutLocationUuid(parentWorkItem.getCloseoutLocationUuid());
                        workItem.setCloseoutLocationOther(parentWorkItem.getCloseoutLocationOther());
                    } else {
                        workItem.setCloseoutDate(null);
                        workItem.setClosedBy(null);
                        workItem.setCloseoutDescription(null);
                    }

                    updatedEventWorkItems.add(workItem);
                    //}
                } else {
                    updateStatusForRegularScenario(workItem, updatedBy, closeOutDate, parentWorkItem);
                    updatedEventWorkItems.add(workItem);
                }
            } else {
                updateStatusForRegularScenario(workItem, updatedBy, closeOutDate, parentWorkItem);
                updatedEventWorkItems.add(workItem);
            }
        });

        eventWorkItemRepository.saveAll(updatedEventWorkItems);

        return updatedEventWorkItems.stream().collect(Collectors.toMap(EventWorkItem::getEventWorkItemId, Function.identity()));
    }

    private void updateStatusForRegularScenario(EventWorkItem workItem, String updatedBy, Date closeOutDate, EventWorkItem parentWorkItem) {
        if (Objects.nonNull(closeOutDate)) {
            workItem.setCloseoutDate(closeOutDate);
            workItem.setStatus(StatusList.CLOSED.name());
            workItem.setLastUpdatedBy(updatedBy);
            workItem.setLastUpdatedDate(new Date());
            workItem.setClosedBy(updatedBy);
            workItem.setCloseoutDescription(parentWorkItem.getCloseoutDescription());
            workItem.setCloseoutLocationUuid(parentWorkItem.getCloseoutLocationUuid());
            workItem.setCloseoutLocationOther(parentWorkItem.getCloseoutLocationOther());
        } else { // Re-open logic should also work
            workItem.setStatus(StatusList.OPEN.name());
            workItem.setCloseoutDate(null);
            workItem.setClosedBy(null);
            workItem.setCloseoutDescription(null);
            workItem.setLastUpdatedBy(updatedBy);
            workItem.setLastUpdatedDate(new Date());
        }
    }

    /**
     * Create new EventWorkItem
     *
     * @param eventWorkItemId EventWorkItemId
     * @param workItemType    WorkItemType
     * @return EventWorkItem
     */
    private EventWorkItem createNewEventWorkItem(Long eventWorkItemId, WorkItemType workItemType) {

        // Fetch WorkItem
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByEventWorkItemId(eventWorkItemId);
        eventWorkItem.setWorkItemType(workItemType);

        // Convert EventWorkItem to EventWorkItemDto
        EventWorkItemDto eventWorkItemDto = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItem);
        return eventWorkItemRepository.save(eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(eventWorkItemDto));
    }

    public PartsCommentsMetaTagCodesDto getAllPartsCommentsMetaTagCodes(Long eventWorkItemUid, String[] workItemTypeParameters, UUID workItemTypeUuid) {
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByEventWorkItemId(eventWorkItemUid);
        PartsCommentsMetaTagCodesDto partsCommentsMetaTagCodesDto = new PartsCommentsMetaTagCodesDto();
        List<EventPartsDto> eventParts = eventPartsService.getEventPartsByEventWorkItemUuid(String.valueOf(eventWorkItem.getUuid()));
        List<EventCommentsDto> eventComments = eventCommentsService.getEventCommentsByEventWorkItem(String.valueOf(eventWorkItem.getUuid()));
        List<EventWorkItemMetaTagsDto> eventWorkItemMetaTags = eventWorkItemMetaTagsService.getEventWorkItemMetaTagsByEventWorkItem(eventWorkItemUid);
        Set<String> workItemTypeValues = workItemTypeParametersService.getWorkItemTypeValuesByWorkItemTypeAndWorkItemTypeParameters(workItemTypeUuid, workItemTypeParameters);
        List<SelectedMetaTagCodesResponseDto> selectedMetaTagCodesForEventWorkItem = eventsSupport.fetchAllSelectedMetaTagCodesForEventWorkItem(eventWorkItemMetaTags, workItemTypeValues);
        partsCommentsMetaTagCodesDto.setEventParts(eventParts);
        partsCommentsMetaTagCodesDto.setEventComments(eventComments);
        partsCommentsMetaTagCodesDto.setSelectedMetaTagCodesResponse(selectedMetaTagCodesForEventWorkItem);
        return partsCommentsMetaTagCodesDto;
    }

    @Transactional
    public void linkingWorkItems(Set<UUID> eventWorkItemUuids, String lastUpdatedBy) {

        try {
            List<EventWorkItem> eventWorkItemList = eventWorkItemRepository
                    .findAllEventWorkItemsAndAlreadyLinkedEventWorkItemsByWorkItemIds(eventWorkItemUuids);

            List<EventWorkItem> eventWorkItems = eventWorkItemList;

            if (CollectionUtils.isEmpty(eventWorkItems)) {
                return;
            }
            // Group by WorkItemTypeId and sort each group by createdDate
            Map<Long, List<EventWorkItem>> groupedByWorkItemTypeId =
                    eventWorkItems.stream()
                            .collect(Collectors.groupingBy(ewi -> ewi.getWorkItemType().getWorkItemTypeId()));

            // Get parameter values for each workItemTypeId
            Set<Long> workItemTypeIds = groupedByWorkItemTypeId.keySet();
            Map<Long, String> workItemTypeIdToParameterValueMap = getWorkItemTypeIdToParameterValueMap(workItemTypeIds);

            // Find the minimum parameter value (parsed as int)
            OptionalInt minValueOpt = workItemTypeIdToParameterValueMap.values().stream()
                    .mapToInt(Integer::parseInt)
                    .min();

            // Collect all workItemTypeIds with that minimum value
            List<Long> minWorkItemTypeIds;
            int minValue = minValueOpt.getAsInt();
            minWorkItemTypeIds = workItemTypeIdToParameterValueMap.entrySet().stream()
                    .filter(entry -> Integer.parseInt(entry.getValue()) == minValue)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            // Flatten matching groups into a list of EventWorkItems
            List<EventWorkItem> matchingEventWorkItems = minWorkItemTypeIds.stream()
                    .map(groupedByWorkItemTypeId::get)
                    .filter(Objects::nonNull)
                    .flatMap(List::stream)
                    .toList();

            // Pick the earliest createdDate among these as the parent
            EventWorkItem parent = matchingEventWorkItems.stream()
                    .min(Comparator.comparing(EventWorkItem::getCreatedDate))
                    .filter(item -> minWorkItemTypeIds.contains(item.getWorkItemType().getWorkItemTypeId()))
                    .orElseThrow();

            Long parentId = parent.getEventWorkItemId();
            parent.setDuplicateEventWorkItemId(null); // Mark parent
            parent.setLastUpdatedBy(lastUpdatedBy);

            // Get eventWorkItemIds already linked to parent
            List<Long> alreadyChildEventWorkItems = eventWorkItemList.stream()
                    .filter(eventWorkItem -> parentId.equals(eventWorkItem.getDuplicateEventWorkItemId()))
                    .map(EventWorkItem::getEventWorkItemId)
                    .toList();

            // Mark all others as duplicates of the parent
            eventWorkItems.stream()
                    .filter(eventWorkItem -> !eventWorkItem.getEventWorkItemId().equals(parentId))
                    .forEach(eventWorkItem -> {
                        eventWorkItem.setDuplicateEventWorkItemId(parentId);
                        eventWorkItem.setLastUpdatedBy(lastUpdatedBy);
                    });

            // Save all
            List<EventWorkItem> savedEventWorkItems = StreamSupport
                    .stream(eventWorkItemRepository.saveAll(eventWorkItems).spliterator(), false)
                    .toList();

            // Get mapping of workItemCode -> parameter values
            Map<String, List<String>> workItemCodeAndWorkItemTypeParamValueMap = workItemCodeAndWorkItemParameterValuesMap();
            // Get metatag codes for all work item types relevant to metagroup_close and metagroup_other
            Map<String, Set<UUID>> workItemTypeParameterValueAndMetaTagCodeIdsMap = eventsSupport.getMetaTagCodeIdsForWorkItemTypes(
                    eventWorkItems.stream()
                            .map(eventWorkItem -> eventWorkItem.getWorkItemType().getUuid().toString()).toList(),
                    METAGROUP_CLOSE);
            Map<String, Set<UUID>> metaGroupOther = eventsSupport.getMetaTagCodeIdsForWorkItemTypes(
                    eventWorkItems.stream()
                            .map(eventWorkItem -> eventWorkItem.getWorkItemType().getUuid().toString()).toList(),
                    METAGROUP_OTHER);
            metaGroupOther.keySet().forEach(key -> {
                if (workItemTypeParameterValueAndMetaTagCodeIdsMap.containsKey(key)) {
                    Set<UUID> uuids = workItemTypeParameterValueAndMetaTagCodeIdsMap.get(key);
                    uuids.addAll(metaGroupOther.get(key));
                    workItemTypeParameterValueAndMetaTagCodeIdsMap.put(key, uuids);
                } else {
                    workItemTypeParameterValueAndMetaTagCodeIdsMap.put(key, metaGroupOther.get(key));
                }
            });
            // parent EventWorkItem
            EventWorkItem parentEventWorkItem = savedEventWorkItems.stream()
                    .filter(item -> item.getDuplicateEventWorkItemId() == null)
                    .findFirst()
                    .orElseThrow();

            // child EventWorkItems
            List<EventWorkItem> childEventWorkItems = savedEventWorkItems.stream()
                    .filter(item -> item.getDuplicateEventWorkItemId() != null)
                    .toList();
            List<String> deferredMetaTagCodesUuids = workItemTypeParametersRepository
                    .findByWorkItemTypeParameterEqualsAndStatusEqualsAndDeleted(DEFERRED_WORK_ITEM_TYPE_PARAMETER,
                            StatusList.Active.name(), false).stream().map(WorkItemTypeParameters::getWorkItemTypeValue)
                    .toList();

            // Get parent metatag code UUIDs relevant for "metagroup_close" and "metagroup_other"
            String parentWorkItemCode = parentEventWorkItem.getWorkItemType().getWorkItemCode();
            List<String> parentWorkItemTypeParamValue = workItemCodeAndWorkItemTypeParamValueMap.get(parentWorkItemCode);
            Set<UUID> parentMetaTagCodeUuids = parentWorkItemTypeParamValue.stream()
                    .map(value -> workItemTypeParameterValueAndMetaTagCodeIdsMap.getOrDefault(value, Collections.emptySet()))
                    .flatMap(Set::stream)
                    .collect(Collectors.toSet());
            // Fetch parent's active metatags
            Set<EventWorkItemMetaTags> parentMetaTagCodes = eventWorkItemMetaTagsRepository.findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(List.of(parentEventWorkItem.getEventWorkItemId()), StatusList.Active.name(),
                    false);
            // Filter relevant parent meta tag entries
            Set<EventWorkItemMetaTags> filteredParentMetaTags = parentMetaTagCodes.stream()
                    .filter(metaTag -> parentMetaTagCodeUuids.contains(metaTag.getMetaTagCodeUuid()))
                    .collect(Collectors.toSet());

            // Prepare map of child UUID -> metaTagCodeIds
            Map<UUID, Set<UUID>> childWorkItemIdToMetaTagCodeIdsMap = childEventWorkItems.stream()
                    .collect(Collectors.toMap(
                            EventWorkItem::getUuid,
                            childEventWorkItem -> {
                                String childWorkItemCode = childEventWorkItem.getWorkItemType().getWorkItemCode();
                                List<String> childParamValues = workItemCodeAndWorkItemTypeParamValueMap.getOrDefault(childWorkItemCode, Collections.emptyList());

                                return childParamValues.stream()
                                        .map(paramValue -> workItemTypeParameterValueAndMetaTagCodeIdsMap.getOrDefault(paramValue, Collections.emptySet()))
                                        .flatMap(Set::stream)
                                        .collect(Collectors.toSet());
                            }
                    ));

            // Build map of child UUID -> EventWorkItem for easy access
            Map<UUID, EventWorkItem> childWorkItemIdToEventWorkItemMap = childEventWorkItems.stream()
                    .collect(Collectors.toMap(EventWorkItem::getUuid, Function.identity()));

            // Gather all child meta tag UUIDs that are relevant
            Set<UUID> allChildMetaTagCodeIds = childEventWorkItems.stream()
                    .map(EventWorkItem::getUuid)
                    .map(childWorkItemIdToMetaTagCodeIdsMap::get)
                    .filter(Objects::nonNull)
                    .flatMap(Set::stream)
                    .collect(Collectors.toSet());

            // Fetch active metatags for all child work items
            Set<EventWorkItemMetaTags> childEventWorkItemMetaTags = eventWorkItemMetaTagsRepository.findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(childEventWorkItems.stream()
                    .map(EventWorkItem::getEventWorkItemId).toList(), StatusList.Active.name(), false);

            if (ObjectUtils.isNotEmpty(childEventWorkItemMetaTags)) {
                // Filter only metagroup_close meta tags, and exclude those whose eventWorkItemId is in alreadyChildEventWorkItems
                List<EventWorkItemMetaTags> filteredMetaTags = childEventWorkItemMetaTags.stream()
                        .filter(metaTag -> metaTag.getMetaTagCodeUuid() != null &&
                                allChildMetaTagCodeIds.contains(metaTag.getMetaTagCodeUuid()) &&
                                !alreadyChildEventWorkItems.contains(metaTag.getEventWorkItem().getEventWorkItemId()))
                        .toList();

                // Inactive the childEventWorkItemMetaTags
                filteredMetaTags.forEach(eventWorkItemMetaTags -> {
                    eventWorkItemMetaTags.setStatus(StatusList.InActive.name());
                    eventWorkItemMetaTags.setDeleted(true);
                });

                // Inactive the childEventWorkItemMetaTags
                eventWorkItemMetaTagsRepository.saveAll(filteredMetaTags);
            }
            childEventWorkItems.forEach(eventWorkItem -> {
                eventWorkItem.setStatus(StatusList.OPEN.name());
                eventWorkItem.setCloseoutDescription(null);
                eventWorkItem.setCloseoutDate(null);
            });
            eventWorkItemRepository.saveAll(childEventWorkItems);

            // Build new list of child meta tags based on parent mappings
            List<EventWorkItemMetaTags> eventWorkItemMetaTagCodes = new ArrayList<>();
            List<EventWorkItem> deferredChildWorkItems = new ArrayList<>();
            // Iterate over each child work item and its corresponding meta tag code IDs
            for (Map.Entry<UUID, Set<UUID>> childEntry : childWorkItemIdToMetaTagCodeIdsMap.entrySet()) {
                UUID childWorkItemId = childEntry.getKey();
                Set<UUID> childMetaTagCodeIds = childEntry.getValue();
                EventWorkItem childEventWorkItem = childWorkItemIdToEventWorkItemMap.get(childWorkItemId);

                for (EventWorkItemMetaTags eventWorkItemMetaTags : filteredParentMetaTags) {
                    UUID parentMetaTagCodeId = eventWorkItemMetaTags.getMetaTagCodeUuid();
                    if (childMetaTagCodeIds.contains(parentMetaTagCodeId)) {
                        // Add matching meta tag to child
                        EventWorkItemMetaTags workItemMetaTags = metaTagCodeSupport.prepareEventWorkItemMetaTags(
                                childEventWorkItem,
                                String.valueOf(parentMetaTagCodeId),
                                eventWorkItemMetaTags.getMetaTagText(),
                                lastUpdatedBy
                        );
                        eventWorkItemMetaTagCodes.add(workItemMetaTags);

                        // Check if the matched parentMetaTagCodeId is a deferred tag
                        if (deferredMetaTagCodesUuids.contains(parentMetaTagCodeId.toString())) {
                            // Set child status to DEFERRED and closeout date to now
                            childEventWorkItem.setStatus(StatusList.DEFERRED.name());
                            childEventWorkItem.setCloseoutDate(
                                    Date.from(LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant()));
                            childEventWorkItem.setLastUpdatedBy(lastUpdatedBy);
                            childEventWorkItem.setLastUpdatedDate(Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()));

                            deferredChildWorkItems.add(childEventWorkItem);
                        }
                    }
                }
            }

            // After loop, save deferred children
            eventWorkItemRepository.saveAll(deferredChildWorkItems);

            // Filter out duplicates already linked earlier
            List<EventWorkItemMetaTags> eventWorkItemMetaTagCodesToSave = eventWorkItemMetaTagCodes.stream()
                    .filter(tag -> !alreadyChildEventWorkItems.contains(tag.getEventWorkItem().getEventWorkItemId()))
                    .collect(Collectors.toList());

            // Save the final list of new child metaTags
            eventWorkItemMetaTagsRepository.saveAll(eventWorkItemMetaTagCodesToSave);
        } catch (Exception e) {
            throw new ApplicationException(FAILED_TO_LINK_WORK_ITEMS);
        }

    }

    public Map<Long, String> getWorkItemTypeIdToParameterValueMap(Set<Long> workItemTypeIds) {
        List<WorkItemTypeParameters> workItemTypeParameters = workItemTypeParametersRepository.findAllByStatusAndDeletedAndWorkItemTypeParameterAndWorkItemType_WorkItemTypeIdIn(
                StatusList.Active.name(), false, EVENT_TYPE_PARAMETER_LINKING_WORK_ITEM, workItemTypeIds);
        return workItemTypeParameters.stream()
                .filter(param -> param.getWorkItemType() != null)
                .map(param -> {
                    WorkItemType workItemType = param.getWorkItemType();
                    Long workItemTypeId = workItemType != null ? workItemType.getWorkItemTypeId() : null;
                    return workItemTypeId != null ? Map.entry(workItemTypeId, param.getWorkItemTypeValue()) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (val1, val2) -> val1
                ));
    }

    private Map<String, List<String>> workItemCodeAndWorkItemParameterValuesMap() {
        List<WorkItemTypeParameters> workItemTypeParameters = workItemTypeParametersRepository
                .findAllByStatusAndDeletedAndWorkItemTypeParameterIn(StatusList.Active.name(), Boolean.FALSE, List.of(METAGROUP_CLOSE, METAGROUP_OTHER));
        return workItemTypeParameters.stream()
                .collect(Collectors.groupingBy(
                        param -> param.getWorkItemType().getWorkItemCode(),
                        Collectors.mapping(WorkItemTypeParameters::getWorkItemTypeValue, Collectors.toList())));
    }

    public void unLinkingWorkItems(Set<UUID> eventWorkItemUuids, String lastUpdatedBy) {
        List<EventWorkItem> eventWorkItemList =
                eventWorkItemRepository.findAllEventWorkItemsAndAlreadyLinkedEventWorkItemsByWorkItemIds(eventWorkItemUuids);

        eventWorkItemList.forEach(eventWorkItem -> {
            eventWorkItem.setDuplicateEventWorkItemId(null);
            eventWorkItem.setLastUpdatedBy(lastUpdatedBy);
        });
        eventWorkItemRepository.saveAll(eventWorkItemList);
    }

    public List<EventWorkItemHierarchyDTO> getEventWorkItemHierarchyByShoppingEventUuid(UUID shoppingEventUuid) {

        try {
            // Fetch all active, non-deleted EventWorkItems
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEventUuidAndStatusIsNotAndDeletedOrderByEventDate(shoppingEventUuid, StatusList.InActive.name(), false);

            // Filter EventWorkItems by those having hierarchy parameter
            Set<Long> workItemTypeIds = eventWorkItems.stream().map(ewi -> ewi.getWorkItemType().getWorkItemTypeId()).collect(Collectors.toSet());

            Set<Long> allowedWorkItemTypeIds = workItemTypeParametersRepository.findAllByStatusAndDeletedAndWorkItemTypeParameterAndWorkItemType_WorkItemTypeIdIn(
                            StatusList.Active.name(), false, EVENT_TYPE_PARAMETER_LINKING_WORK_ITEM, workItemTypeIds).stream()
                    .map(param -> param.getWorkItemType().getWorkItemTypeId())
                    .collect(Collectors.toSet());

            /*// Return empty if no allowed workItemTypeIds
            if (allowedWorkItemTypeIds.isEmpty()) {
                return Collections.emptyList();
            }*/

            List<EventWorkItemDto> eventWorkItemDtoList = eventWorkItems.stream()
                    .map(ewi -> {
                        EventWorkItemDto eventWorkItemDto = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(ewi);
                        eventWorkItemDto.setEventWorkItemId(ewi.getEventWorkItemId());

                        if (ObjectUtils.isNotEmpty(ewi.getEvent())) {
                            eventWorkItemDto.setEvent(eventSupport.mapEventToEventDto(ewi.getEvent()));
                        }

                        // Mark eventWorkItemHierarchy = true only for allowed type IDs
                        if (allowedWorkItemTypeIds.contains(ewi.getWorkItemType().getWorkItemTypeId())) {
                            eventWorkItemDto.setEventWorkItemHierarchy(true);
                        }

                        return eventWorkItemDto;
                    })
                    .toList();

            // Group DTOs into parent and children
            Map<Long, EventWorkItemHierarchyDTO> parentMap = new HashMap<>();
            Map<Long, List<EventWorkItemDto>> childrenMap = new HashMap<>();

            for (EventWorkItemDto dto : eventWorkItemDtoList) {
                Long parentId = dto.getDuplicateEventWorkItemUid();
                if (ObjectUtils.isEmpty(parentId)) {
                    parentMap.put(dto.getEventWorkItemId(), new EventWorkItemHierarchyDTO(dto, new ArrayList<>()));
                } else {
                    childrenMap.computeIfAbsent(parentId, k -> new ArrayList<>()).add(dto);
                }
            }

            // Sort child items and attach to parent
            childrenMap.forEach((parentId, children) -> {
                children.sort(Comparator.comparing(EventWorkItemDto::getCreatedDate).reversed());
                EventWorkItemHierarchyDTO parent = parentMap.get(parentId);
                if (ObjectUtils.isNotEmpty(parent)) {
                    parent.getChildEventWorkItems().addAll(children);
                }
            });

            // Return sorted parent hierarchy DTOs
            return parentMap.values().stream().sorted(Comparator.comparing((EventWorkItemHierarchyDTO dto) -> dto.getParentWorkItem().getCreatedDate()).reversed()).toList();
        } catch (Exception e) {
            throw new ApplicationException(EVENT_WORK_ITEMS_NOT_FOUND_MESSAGE);
        }
    }

    public Boolean checkAllCreateMetaTagCodesSavedForWorkItemType(Long eventWorkItemUid, UUID workItemTypeUuid, String assetUuid) {
        try {
            Set<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository.findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(List.of(eventWorkItemUid), StatusList.Active.name(), false);
            Set<WorkItemTypeParameters> workItemTypeParameters = workItemTypeParametersRepository.findAllByWorkItemType_UuidEqualsAndWorkItemTypeParameterEqualsAndStatusEquals(workItemTypeUuid, METAGROUP_CREATE, StatusList.Active.name());
            return eventsSupport.checkAllCreateMetaTagCodesSavedForWorkItemType(eventWorkItemMetaTags.stream().map(EventWorkItemMetaTags::getMetaTagCodeUuid).collect(Collectors.toSet()),
                    workItemTypeParameters.stream().map(WorkItemTypeParameters::getWorkItemTypeValue).collect(Collectors.toSet()), assetUuid);

        } catch (Exception e) {
            throw new ApplicationException(EXCEPTION_WHILE_CHECKING_ALL_CREATE_METATAGCODES_FOR_WORK_ITEM_TYPE);
        }
    }

    public List<EventWorkItemDto> getAllWorkItemsAttachedToShopping(UUID shoppingEventUuid) {

        // Fetch all active, non-deleted EventWorkItems
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEventUuidAndStatusIsNotAndDeletedOrderByEventDate(
                shoppingEventUuid, StatusList.InActive.name(), false);

        return eventWorkItems.stream().map(ewi -> eventWorkItemSupport
                .mapEventWorkItemToEventWorkItemDto(ewi)).toList();
    }
}
