package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.alerts.common.dto.AlertsMappings;
import com.progressrail.lts.alerts.common.dto.NotificationTriggerType;
import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.jpa.entity.*;
import com.progressrail.lts.events.ms.crud.jpa.repository.*;
import com.progressrail.lts.events.ms.crud.service.exception.*;
import com.progressrail.lts.events.ms.support.*;
import com.progressrail.lts.masterdata.common.dto.*;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.persistence.criteria.*;
import javax.transaction.Transactional;
import java.io.IOException;
import java.text.ParseException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;
import static java.util.stream.Collectors.groupingBy;
import static org.apache.commons.lang3.ObjectUtils.isNotEmpty;

@Service
public class EventService {

    @Autowired
    ShoppingTypeWorkItemRepository shoppingTypeWorkItemRepository;
    @Autowired
    ModificationRepository modificationRepository;
    @Autowired
    WorkItemTypeRepository workItemTypeRepository;
    @Autowired
    WorkItemTypeParametersRepository workItemTypeParametersRepository;
    @Autowired
    EventSupport eventSupport;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private EventTypeRepository eventTypeRepository;
    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;
    @Autowired
    private EventCommentsRepository eventCommentsRepository;
    @Autowired
    private ShoppingTypeRepository shoppingTypeRepository;
    @Autowired
    private EventWorkItemService eventWorkItemService;
    @Autowired
    private EventWorkItemMetaTagsRepository eventWorkItemMetaTagsRepository;
    @Autowired
    private EventWorkItemMetaTagsService eventWorkItemMetaTagsService;
    @Autowired
    private EventCommentsService eventCommentsService;
    @Autowired
    private AlertsAsyncService alertsAsyncService;
    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private EventPartsRepository eventPartsRepository;

    @Autowired
    private AlertUtils alertUtils;

    @Autowired
    private EventTypeSupport eventTypeSupport;
    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;
    @Autowired
    private EventCommentsSupport eventCommentsSupport;
    @Autowired
    private ShoppingTypeSupport shoppingTypeSupport;
    @Autowired
    private EventWorkItemSupport eventWorkItemSupport;
    @Autowired
    private EventPartsSupport eventPartsSupport;
    @Autowired
    private EventsUtils eventsUtils;
    @Autowired
    private ExcelSupport excelSupport;
    @Autowired
    private MetaTagCodeSupport metaTagCodeSupport;

    @Autowired
    private EventTypeParametersRepository eventTypeParametersRepository;
    private String railRoadDefectLevelMetaTagCodeUuid;

    public List<EventDto> getAll() {

        List<EventDto> eventDtos = new ArrayList<>();
        eventRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> eventDtos.add(eventSupport.mapEventToEventDto(x)));

        return eventDtos;
    }

    public EventDto getByUuid(@NonNull final String uuid) {
        return eventSupport.mapEventToEventDto(eventRepository.findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public EventDto createEvent(final EventDto eventDto) {

        //First Create the Event
        Event initialEvent = eventSupport.mapEventDtoToEvent(eventDto);
        if (StringUtils.equals(EVENT_TYPE_CODE_SHOPPING, initialEvent.getEventType().getEventTypeCode())) {
            Event shoppingEvent = checkIfCreatingAnotherShoppingEvent(initialEvent);
            if (initialEvent.getEventType().getSelectable() && Objects.nonNull(shoppingEvent)) {
                eventDto.getEventWorkItem().setShoppingEvent(eventSupport.mapEventToEventDto(shoppingEvent));
            }
        }

        Event event = eventRepository.save(initialEvent);

        EventDto savedEventDto = eventSupport.mapEventToEventDto(event);
        EventDto createdEventDto = EventDto.builder().uuid(String.valueOf(event.getUuid()))
                .eventType(eventTypeSupport.mapEventTypeToEventTypeDto(event.getEventType())).build();
        EventWorkItemDto preparedEventWorkItemDto = eventDto.getEventWorkItem();
        preparedEventWorkItemDto.setEvent(createdEventDto);

        if(StringUtils.equalsIgnoreCase(EVENT_TYPE_CODE_DSF, event.getEventType().getEventTypeCode()) && Objects.nonNull(
                eventDto.getEventWorkItem().getCloseoutLocationUuid())) {
            preparedEventWorkItemDto.setCloseoutDate(new Date());
            preparedEventWorkItemDto.setClosedBy(event.getCreatedBy());
            preparedEventWorkItemDto.setCloseoutDescription(DSF_EVENT_CLOSED);

            event.setStatus(StatusList.CLOSED.name());
            event.setEventCloseDate(new Date());
            savedEventDto.setStatus(StatusList.CLOSED.name());
            savedEventDto.setEventCloseDate(event.getEventCloseDate());
        }

        // #1209 Add selectable events to an existing open shopping event.
        WorkItemType workItemType = event.getEventType().getWorkItemType();
        if (workItemType.getShoppingTask() && !StringUtils.equalsIgnoreCase(workItemType.getCreateDuringShopping(),
                CreateDuringShopping.SelectEvent.name())) {
            Event shoppingEvent = eventRepository.findByStatusAndAssetUuidAndEventType_EventTypeCode(
                    StatusList.SHOPPED.name(), initialEvent.getAssetUuid(), EVENT_TYPE_CODE_SHOPPING);
            if (ObjectUtils.isNotEmpty(shoppingEvent)) {
                preparedEventWorkItemDto.setShoppingEvent(eventSupport.mapEventToEventDto(shoppingEvent));
            }
        }

        preparedEventWorkItemDto.setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemType));

        //create event work item
        EventWorkItemDto eventWorkItemDto = eventWorkItemService.createEventWorkItem(preparedEventWorkItemDto);
        //update event table
        event.setEventWorkItemId(eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(eventWorkItemDto
                .getUuid())).getEventWorkItemId());

        eventRepository.save(event);
        List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsList = new ArrayList<>();
        //create event work item meta tags
        if (CollectionUtils.isNotEmpty(eventDto.getEventWorkItemMetaTags())) {
            EventWorkItemDto createdEventWorkItemDto = EventWorkItemDto.builder().build();
            createdEventWorkItemDto.setUuid(eventWorkItemDto.getUuid());
            eventDto.getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> eventWorkItemMetaTagsDto
                    .setEventWorkItem(createdEventWorkItemDto));
            eventWorkItemMetaTagsList = eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(
                    eventDto.getEventWorkItemMetaTags());
        }
        //create event Comments
        eventDto.getEventComments().setEventWorkItem(eventWorkItemDto);
        EventCommentsDto eventComments = new EventCommentsDto();
        if (StringUtils.isNotBlank(eventDto.getEventComments().getCommentText())) {
            eventComments = eventCommentsService.createEventComments(eventDto.getEventComments(), false);
        }

        savedEventDto.setEventWorkItem((eventWorkItemDto));


        // mail sending
        Set<UUID> assetUuids = new HashSet<>();
        assetUuids.add(eventSupport.getUuidFromString(savedEventDto.getAssetUuid()));
        savedEventDto.setEventWorkItemMetaTags(eventWorkItemMetaTagsList);
        savedEventDto.setEventWorkItemUid(event.getEventWorkItemId());
        savedEventDto.setEventComments(eventComments);

        LinkedHashSet<EventUnitIdDto> eventAndUnitInformation = eventsSupport.getEventAndUnitInformation(List.of(savedEventDto), assetUuids, new HashMap<>());
        if (CollectionUtils.isNotEmpty(eventAndUnitInformation)) {
            Optional<EventUnitIdDto> optionalEventUnitIdDto = eventAndUnitInformation.stream().findFirst();
            if (optionalEventUnitIdDto.isPresent()) {

                EventUnitIdDto eventUnitIdDto = optionalEventUnitIdDto.get();
                Map<String, String> metaTextMap = new HashMap<>();
                List<MetaTagCodeDto> metaTagCodes = eventUnitIdDto.getEvent().getEventWorkItemMetaTags().stream().map(
                        eventWorkItemMetaTagsDto -> {
                            // Refactor: remove this multiple rest template call to one single call
                            MetaTagCodeDto metaTagCode = eventsSupport.getMetaTagCodeByUuid(eventWorkItemMetaTagsDto
                                    .getMetaTagCodeUuid());
                            if(StringUtils.equals(metaTagCode.getMetaTag().getDataType(), META_TEXT_DATA_TYPE)) {
                                metaTextMap.put(metaTagCode.getUuid(), eventWorkItemMetaTagsDto.getMetaTagText());
                            } else if (StringUtils.equals(metaTagCode.getMetaTag().getDataType(), META_DATE_DATA_TYPE)) {
                                if(Objects.nonNull(eventWorkItemMetaTagsDto.getMetaDate())) {
                                    metaTextMap.put(metaTagCode.getUuid(), eventWorkItemMetaTagsDto.getMetaDate().toString());
                                } else {
                                    metaTextMap.put(metaTagCode.getUuid(), "N/A");
                                }
                            }

                            return metaTagCode;
                        }).collect(Collectors.toList());

                List<String> fleetDescriptions = new ArrayList<>();
                List<FleetAssetDto> fleetAssetsByAssetUuid = eventsSupport.getFleetAssetsByAssetUuid(eventUnitIdDto.getEvent().getAssetUuid());
                if (CollectionUtils.isNotEmpty(fleetAssetsByAssetUuid)) {
                    fleetDescriptions.addAll(fleetAssetsByAssetUuid.stream().map(fleetAssetDto -> fleetAssetDto
                            .getFleet().getFleetDescription()).toList());
                }
                if (CollectionUtils.isNotEmpty(metaTagCodes)) {
                    List<MetaTagCodeDto> failureCodes = metaTagCodes.stream().filter(metaTagCodeDto -> StringUtils.equalsIgnoreCase(
                            metaTagCodeDto.getMetaTag().getMetaName(), FAILURE_CODES)).toList();

                    MetaTagCodeDto failureCode = failureCodes.stream().findFirst().orElse(null);
                    MetaTagCodeDto parentCode = (failureCode != null)
                            ? eventsSupport.getMetaTagCodeById(failureCode.getParentUuid())
                            : null;

                    alertsAsyncService.sendMail(eventUnitIdDto, metaTagCodes, failureCode, parentCode,
                                    metaTextMap, fleetDescriptions, NotificationTriggerType.CREATE.getKey());
                } else {
                    alertsAsyncService.sendMail(eventUnitIdDto, metaTagCodes, null, null,
                            metaTextMap, fleetDescriptions, NotificationTriggerType.CREATE.getKey());
                }

            }
        }

        return savedEventDto;
    }

    public EventDto updateByUuid(@NonNull final String uuid, EventDto eventDto) {

        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventSupport.mapEventDtoToEvent(event, eventDto);
        checkIfCreatingAnotherShoppingEvent(event);

        return eventSupport.mapEventToEventDto(eventRepository.save(event));
    }

    public EventDto closeEvent(@NonNull final String uuid, EventDto eventDto) {

        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventSupport.mapEventDtoToEvent(event, eventDto);

        //update event work item
        EventWorkItemDto eventWorkItemDto = eventWorkItemService.updateByUuid(eventDto.getEventWorkItem().getUuid()
                , eventDto.getEventWorkItem());
        // create record in event_workitem_meta_tags
        if (CollectionUtils.isNotEmpty(eventDto.getEventWorkItemMetaTags())) {
            EventWorkItemDto createdEventWorkItemDto = EventWorkItemDto.builder().build();
            createdEventWorkItemDto.setUuid(eventWorkItemDto.getUuid());
            eventDto.getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> eventWorkItemMetaTagsDto
                    .setEventWorkItem(createdEventWorkItemDto));
            eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(eventDto.getEventWorkItemMetaTags());
        }
        checkIfCreatingAnotherShoppingEvent(event);

        return eventSupport.mapEventToEventDto(eventRepository.save(event));
    }
/* Remove
    *//**
     * Update Event
     *
     * @param eventDto EventDto
     * @return Updated EventDto
     *//*
    public EventDto updateEvent(EventDto eventDto) {

        // Fetch event
        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(eventDto.getUuid()));

        if (Objects.nonNull(event)) {
            // Map eventDto to event
            eventSupport.mapEventDtoToEvent(event, eventDto);
            event.setStatus(eventDto.getStatus());

            // Fetch all WorkItems for event
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByEvent(event);

            // Fetch deferred MetaTagCodeIds
            List<UUID> deferredMetaTagCodesUuids = eventsSupport.getMetaTagCodeUuid(META_TAG_CODE_DEFERRED);
            if (CollectionUtils.isNotEmpty(deferredMetaTagCodesUuids)) {

                // Check if any WorkItem is deferred
                List<EventWorkItemMetaTags> eventWorkItemMetaTagsList = eventWorkItemMetaTagsRepository.
                        findByEventWorkItemInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(eventWorkItems,
                                deferredMetaTagCodesUuids, StatusList.Active.name(), false);
                if (CollectionUtils.isNotEmpty(eventWorkItemMetaTagsList)) {

                    // Prepare WorkItem
                    EventWorkItem eventWorkItem = createEventWorkItem(eventWorkItemRepository.findByEventWorkItemId(
                            event.getEventWorkItemId()));

                    // Save WorkItem
                    EventWorkItem newEventWorkItem = eventWorkItemRepository.save(eventWorkItem);

                    // Update event
                    event.setStatus(StatusList.OPEN.name());
                    event.setEventWorkItemId(newEventWorkItem.getEventWorkItemId());

                    return eventSupport.mapEventToEventDto(eventRepository.save(event));
                }
            }
            checkIfCreatingAnotherShoppingEvent(event);

            return eventSupport.mapEventToEventDto(eventRepository.save(event));
        } else {
            throw new ResourceNotFoundException(String.format(EVENT_NOT_AVAILABLE, eventSupport.getUuidFromString(
                    eventDto.getUuid())));
        }
    }*/

    public Page<EventUnitIdDto> getAllEventsByUserAndAssetAndEventType(AssetEventsDto assetEventsDto, Pageable pageable, String[] statuses) {
        /*Set<AssetOwnerDto> assetOwnerDtos = eventsSupport.fetchAssetOwnersBySearchItem(assetEventsDto);
        Map<UUID, UnitInfoDto> unitInfoMap = eventsSupport.getUuidUnitInfoDtoMap(assetOwnerDtos);*/

        Set<AssetOwnerSummary> assetOwnerSummarySet = eventsSupport.assetLookUpV2_1(assetEventsDto.getSearchItem(),
                assetEventsDto.getFleetUuids(), true);
        Map<UUID, UnitInfoDto> unitInfoMap = eventsSupport.getUuidUnitInfoDtoMapFromAssetOwnerSummary(assetOwnerSummarySet);
        Set<UUID> assetUuids = unitInfoMap.keySet();
        Page<Event> pageableEvents = getEventsForAssetLookup(assetEventsDto, pageable, assetUuids, statuses);
        Map<String, String> shopLocationNamesMap = new HashMap<>();
        eventsSupport.getAllShopLocations().forEach(shopLocationDto -> shopLocationNamesMap.put(
                shopLocationDto.getUuid(), shopLocationDto.getName()));
        return eventSupport.buildEventUnitIdDto(unitInfoMap, pageableEvents, shopLocationNamesMap);
    }

    public MorningReportResponseDto getAllEventsByUserAndFleetDescription(MorningReportRequestDto morningReportRequestDto, String fleetUuid) {
        Set<AssetOwnerDto> assetOwners = new HashSet<>();
        //Set<AssetOwnerDto> assetOwners = eventsSupport.fetchAssetOwnerByFleetDescriptionAndUserId(morningReportRequestDto.getUserId(), morningReportRequestDto.getFleetDescription());
        if(StringUtils.isNotBlank(fleetUuid)) {
            assetOwners.addAll(eventsSupport.getAssetOwnersByFleetUuids(Set.of(eventSupport.getUuidFromString(fleetUuid))));
        } else {
            assetOwners.addAll(eventsSupport.fetchAssetOwnerByFleetDescriptionAndUserId(morningReportRequestDto.getUserId(), morningReportRequestDto.getFleetDescription()));
        }
        Map<UUID, UnitInfoDto> unitInfoMap = eventsSupport.getUuidUnitInfoDtoMap(assetOwners);
        Set<UUID> assetUuids = unitInfoMap.keySet();

        Date endDate = new Date(morningReportRequestDto.getEventDate().getTime() + TWENTY_FOUR_HOURS_MILLISECONDS);

        List<Event> primaryEvents = eventRepository.findAllByEventDateAndWorkItemTypesAndAssetsAndStatusIsNotAndDeleted(
                Arrays.asList(WORK_ITEM_TYPE_CODE_RF, WORK_ITEM_TYPE_CODE_UNSC), morningReportRequestDto.getEventDate(), endDate, assetUuids, StatusList.InActive.name(), false);

        Map<String, String> shopLocationNamesMap = new HashMap<>();
        eventsSupport.getAllShopLocations().forEach(shopLocationDto -> shopLocationNamesMap.put(
                shopLocationDto.getUuid(), shopLocationDto.getName()));

        List<EventUnitIdDto> primaryEventUnits = eventSupport.getEventUnitIdDtos(unitInfoMap, primaryEvents, false, new HashMap<>()).stream().toList();
        //Map<UUID, List<Event>> roadFailEventsAssetMap = events.stream().collect(groupingBy(Event::getAssetUuid));
        List<Event> roadFailEvents = primaryEvents.stream().filter(event -> StringUtils.equals(event.getEventType()
                .getEventTypeCode(), ROAD_FAIL_EVENT_TYPE_CODE)).toList();
        Map<UUID, List<Event>> roadFailEventsAssetMap = roadFailEvents.stream().collect(groupingBy(Event::getAssetUuid));

        railRoadDefectLevelMetaTagCodeUuid = eventSupport.getStringFromUuid(eventsSupport.getMetaTagCodeUuid(RAILROAD_DEFECT_LEVEL).get(0));
        MorningReportResponseDto morningReportResponse = buildMorningReportResponse(primaryEventUnits,
                morningReportRequestDto.getEventDate(), roadFailEventsAssetMap, shopLocationNamesMap, primaryEvents);

        return prepareMorningFleetInventory(assetOwners, morningReportResponse, roadFailEventsAssetMap.keySet());
    }

    /**
     * Prepare Morning Fleet
     *
     * @param assetOwners AssetOwners
     * @param morningReportResponse MorningReportResponse
     */
    private MorningReportResponseDto prepareMorningFleetInventory(Set<AssetOwnerDto> assetOwners,
                                                                  MorningReportResponseDto morningReportResponse,
                                                                  Set<UUID> primaryEventAssetUuids) {

        List<MorningReportFleetInventoryResponseDto> inventoryList = new ArrayList<>();

        Map<String, List<AssetOwnerDto>> organizationMap = assetOwners.stream()
                .filter(assetOwnerDto -> Objects.nonNull(assetOwnerDto.getOperatorOrganization()))
                .collect(groupingBy(assetOwnerDto -> assetOwnerDto.getOperatorOrganization().getName()));

        organizationMap.keySet().forEach(organization -> {

            Map<String, Map<String, List<AssetOwnerDto>>> map = organizationMap.get(organization).stream()
                    .filter(assetOwner -> Objects.nonNull(assetOwner.getAsset().getModel()) && Objects.nonNull(assetOwner.getAsset().getOrder()))
                    .collect(groupingBy(assetOwner -> assetOwner.getAsset().getModel().getModelCode(),
                            groupingBy(assetOwner -> assetOwner.getAsset().getOrder().getOrderNumber())));
            map.keySet().forEach(modelCode -> {
                Map<String, List<AssetOwnerDto>> orderMap = map.get(modelCode);
                orderMap.keySet().forEach(orderNumber -> {
                    List<AssetOwnerDto> assetOwnerList = orderMap.get(orderNumber);
                    assetOwnerList.sort(Comparator.comparing(AssetOwnerDto::getUnitId));
                    Set<UUID> assetUuids = new HashSet<>();
                    assetOwnerList.forEach(assetOwnerDto -> {
                        if (Objects.nonNull(assetOwnerDto.getAsset())) {
                            assetUuids.add(eventSupport.getUuidFromString(assetOwnerDto.getAsset().getUuid()));
                        }
                    });
                    assetUuids.retainAll(primaryEventAssetUuids);
                    long inServiceUnitsCount = assetOwnerList.stream().filter(assetOwner -> Objects.nonNull(assetOwner.getAsset()
                            .getInServiceDate())).count();
                    MorningReportFleetInventoryResponseDto inventoryDetails = new MorningReportFleetInventoryResponseDto();
                    inventoryDetails.setOrganization(organization);
                    inventoryDetails.setModel(modelCode);
                    inventoryDetails.setOrderNumber(orderNumber);
                    inventoryDetails.setTotalUnits(assetOwnerList.size());
                    inventoryDetails.setTotalInService((int) inServiceUnitsCount);
                    if(CollectionUtils.isNotEmpty(assetOwnerList)) {
                        inventoryDetails.setFirstUnit(assetOwnerList.stream().findFirst().get().getUnitId());
                        inventoryDetails.setLastUnit(assetOwnerList.stream().skip(assetOwnerList.size()-1)
                                .findFirst().get().getUnitId());
                    }
                    inventoryDetails.setTotalFailures(assetUuids.size());

                    inventoryList.add(inventoryDetails);
                });
            });
        });
        morningReportResponse.setInventoryDetails(inventoryList);
        return morningReportResponse;
    }

    public MorningReportShopResponseDto generateMorningReportShop(MorningReportShopRequestDto morningReportShopRequestDto) {

        MorningReportShopResponseDto morningReportShopResponse = new MorningReportShopResponseDto();
        List<CurrentShoppedUnitsDto> currentShoppedUnits = new ArrayList<>();
        List<ShopReleaseUnitDto> yesterdayReleases = new ArrayList<>();
        List<ShopReleaseUnitDto> todayReleases = new ArrayList<>();
        Date currentDate = new Date();
        Date yesterdayStartDate = eventsUtils.removeTime(new Date(currentDate.getTime() - Duration.ofDays(1).toMillis()));
        Date currentStartDate = eventsUtils.removeTime(currentDate);

        Set<MetaTagCodeDto> predictMetaTagCodes = eventsSupport.fetchMetaTagCodesByMetaShortName(List.of(META_TAG_PREDICT_SHORT_NAME));
        Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap = metaTagCodeSupport.getPredictionCodesMap(predictMetaTagCodes);

        // Current Shopped units
        generateCurrentShoppedUnits(morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap, currentShoppedUnits);

        // Yesterday Releases
        generateReleaseUnitsForMorningShopReport(morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap,
                yesterdayReleases, yesterdayStartDate, currentStartDate, false);

        // Today Releases
        generateReleaseUnitsForMorningShopReport(morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap,
                todayReleases, currentStartDate, currentDate, true);

        morningReportShopResponse.setCurrentShoppedUnits(currentShoppedUnits);
        morningReportShopResponse.setYesterdayReleases(yesterdayReleases);
        morningReportShopResponse.setTodayReleases(todayReleases);
        morningReportShopResponse.setYesterdayScoreCard(generateScoreCard(yesterdayStartDate, currentStartDate,
                morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap));
        morningReportShopResponse.setCurrentScoreCard(generateScoreCard(currentStartDate, currentDate,
                morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap));

        return morningReportShopResponse;
    }

    private ScoreCardDto generateScoreCard(Date startDate, Date endDate, UUID shopLocationUuid, Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap) {

        ScoreCardDto scoreCardDto = new ScoreCardDto();

        Set<UUID> todayPredictionCodeUuids = predictMetaTagCodesMap.keySet().stream().filter(
                key -> predictMetaTagCodesMap.get(key).getCode() < 3).collect(Collectors.toSet());

        Set<Event> shoppedEventsBeforeStartDate = eventRepository
                .findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventDateBefore(
                        shopLocationUuid, WORK_ITEM_TYPE_CODE_SH, StatusList.SHOPPED.name(), startDate);

        Set<Event> closedEventsCreatedBeforeStartDate = eventRepository
                .findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventDateBeforeAndEventCloseDateAfter(
                shopLocationUuid, WORK_ITEM_TYPE_CODE_SH, StatusList.CLOSED.name(), startDate, endDate);

        Set<Event> shoppedEventsBetweenDates = eventRepository
                .findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndEventDateBetween(shopLocationUuid,
                        WORK_ITEM_TYPE_CODE_SH, startDate, endDate);

        Set<Event> releasedEventsBetweenDates = eventRepository
                .findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndEventCloseDateBetween(shopLocationUuid,
                        WORK_ITEM_TYPE_CODE_SH, startDate, endDate);

        Set<Event> predictedEvents = eventRepository.fetchUnitsPredicted(shopLocationUuid, startDate, endDate, predictMetaTagCodesMap.keySet());

        Set<Event> todayPredictedEvents = eventRepository.fetchUnitsPredicted(shopLocationUuid, startDate, endDate, todayPredictionCodeUuids);
        List<Event> predictionEventsWithoutReleased = todayPredictedEvents.stream().filter(event ->
                predictionUnitsNotReleased(event, endDate)).toList();

        scoreCardDto.setMorningShopCount(shoppedEventsBeforeStartDate.size()+closedEventsCreatedBeforeStartDate.size());
        scoreCardDto.setUnitsShopped(shoppedEventsBetweenDates.size());
        scoreCardDto.setUnitsReleased(releasedEventsBetweenDates.size());
        scoreCardDto.setUnitsPredicted(predictedEvents.size());
        //final shop count -> mrng shop count + units shopped - units released
        scoreCardDto.setEndShopCount(scoreCardDto.getMorningShopCount()+scoreCardDto.getUnitsShopped()-scoreCardDto.getUnitsReleased());
        scoreCardDto.setPredictedUnitsNotReleased(predictionEventsWithoutReleased.size());
        releasedEventsBetweenDates.retainAll(predictedEvents);
        scoreCardDto.setExtraReleases(releasedEventsBetweenDates.size());


        return scoreCardDto;
    }

    private boolean predictionUnitsNotReleased(Event event, Date endDate) {
        return (StringUtils.equals(StatusList.SHOPPED.name(), event.getStatus())) || (StringUtils.equals(StatusList
                .CLOSED.name(), event.getStatus()) && event.getEventCloseDate().after(endDate));
    }

    private void generateCurrentShoppedUnits(UUID shopLocationUuid, Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap,
                                             List<CurrentShoppedUnitsDto> currentShoppedUnits) {

        Set<Long> eventWorkItemIds = new HashSet<>();
        Map<Long, Event> eventMap = new HashMap<>();
        Set<UUID> shoppingTypeUuidSet = new HashSet<>();

        Set<Event> events = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatus(
                shopLocationUuid, WORK_ITEM_CODE_SH, StatusList.SHOPPED.name());

        Set<EventDto> eventDtoList = prepareEventsForMorningShopReport(events, eventWorkItemIds, eventMap, shoppingTypeUuidSet);

        // Shopping types map
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findAllByUuidIn(shoppingTypeUuidSet);
        Map<UUID, ShoppingType> shoppingTypeMap = shoppingTypes.stream()
                .collect(Collectors.toMap(ShoppingType::getUuid, Function.identity()));

        // Turnover comments map
        Map<UUID, List<EventWorkItem>> turnOverCommentsMap = generateTurnoverCommentsMap(eventMap);

        List<Long> workItemIds = turnOverCommentsMap.values().stream()
                .flatMap(List::stream)
                .map(EventWorkItem::getEventWorkItemId)
                .toList();
        List<EventComments> comments = eventCommentsRepository.findAllByEventWorkItem_EventWorkItemIdInOrderByLastUpdatedDate(workItemIds);
        Map<UUID, List<EventComments>> commentsMap = comments.stream()
                .collect(Collectors.groupingBy(eventComment -> eventComment.getEventWorkItem().getUuid()));

        Map<Long, List<EventWorkItemMetaTags>> predictionWorkItemMap =
                generatePredictionWorkItemMetaTagsMap(predictMetaTagCodesMap, eventWorkItemIds);

        // Fetch EventUnitIdDto for EventDto list
        List<EventUnitIdDto> eventUnitIdDtoSet = eventsSupport.getEventUnitIds(eventDtoList);

        for (EventUnitIdDto eventUnitIdDto : eventUnitIdDtoSet) {
            CurrentShoppedUnitsDto currentShoppedUnit = new CurrentShoppedUnitsDto();
            EventDto event = eventUnitIdDto.getEvent();

            List<EventWorkItem> turnOverEventWorkItems = turnOverCommentsMap.get(
                    eventSupport.getUuidFromString(event.getUuid()));

            currentShoppedUnit.setUnitInfo(eventUnitIdDto.getUnitInfo());

            if (CollectionUtils.isNotEmpty(predictionWorkItemMap.get(event.getEventWorkItemUid()))) {
                currentShoppedUnit.setDayWisePredictions(buildPredictions(
                        predictionWorkItemMap.get(event.getEventWorkItemUid()), predictMetaTagCodesMap));
            }

            currentShoppedUnit.setDwellTime(dwellTimeCalculation(event.getEventDate()));

            if (StringUtils.isNotBlank(event.getReferenceUid()) &&
                    shoppingTypeMap.containsKey(eventSupport.getUuidFromString(event.getReferenceUid()))) {
                currentShoppedUnit.setPrimaryShopStatus(
                        shoppingTypeMap.get(eventSupport.getUuidFromString(event.getReferenceUid()))
                                .getShoppingTypeCode());
            }

            currentShoppedUnit.setEventDescription(event.getEventDescription());

            if (CollectionUtils.isNotEmpty(turnOverEventWorkItems)) {
                List<EventComments> turnOverComments = commentsMap.get(turnOverEventWorkItems.get(0).getUuid());
                if (CollectionUtils.isNotEmpty(turnOverComments)) {
                    List<EventCommentsDto> turnOverCommentsDtoList = turnOverComments.stream()
                            .map(eventCommentsSupport::mapEventCommentsToEventCommentsDto)
                            .collect(Collectors.toList());
                    currentShoppedUnit.setTurnoverComments(turnOverCommentsDtoList);
                }
            }

            currentShoppedUnits.add(currentShoppedUnit);
        }
    }

    private void generateReleaseUnitsForMorningShopReport(UUID shopLocationUuid, Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap,
                                                          List<ShopReleaseUnitDto> shopReleaseUnitDtoList, Date startDate, Date endDate, boolean todayFlag) {

        Set<Long> eventWorkItemIds = new HashSet<>();
        Map<Long, Event> eventMap = new HashMap<>();
        Set<UUID> shoppingTypeUuidSet = new HashSet<>();
        Set<Event> events = eventRepository.getEventsByLocationAndEventTypeAndStatusAndCloseDateBetween(
                shopLocationUuid, EVENT_TYPE_CODE_SHOPPING, StatusList.CLOSED.name(), startDate, endDate);

        Set<EventDto> eventDtoList = prepareEventsForMorningShopReport(events, eventWorkItemIds, eventMap, shoppingTypeUuidSet);

        //Shopping types map
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findAllByUuidIn(shoppingTypeUuidSet);
        Map<UUID, ShoppingType> shoppingTypeMap = shoppingTypes.stream().collect(Collectors.toMap(ShoppingType::getUuid, Function.identity()));

        // Fetch all prediction event workItem metaTags for each event
        Map<Long, List<EventWorkItemMetaTags>> predictionWorkItemMap = generatePredictionWorkItemMetaTagsMap(
                predictMetaTagCodesMap, eventWorkItemIds);

        // Map of EventWorkItem using ids
        Map<Long, EventWorkItem> eventWorkItemMap = generateEventWorkItemMapUsingIds(eventWorkItemIds);

        // Fetch EventUnitIdDto for EventDto list
        List<EventUnitIdDto> eventUnitIdDtoSet = eventsSupport.getEventUnitIds(eventDtoList);

        for (EventUnitIdDto eventUnitIdDto : eventUnitIdDtoSet) {
            ShopReleaseUnitDto shopReleaseUnit = new ShopReleaseUnitDto();
            EventDto event = eventUnitIdDto.getEvent();
            shopReleaseUnit.setUnitInfo(eventUnitIdDto.getUnitInfo());

            // Setting Prediction and CloseOut Description
            if (CollectionUtils.isNotEmpty(predictionWorkItemMap.get(event.getEventWorkItemUid()))) {
                DayWisePredictionsDto dayWisePredictions = buildPredictions(predictionWorkItemMap.get(event.getEventWorkItemUid()), predictMetaTagCodesMap);
                shopReleaseUnit.setPrediction(todayFlag ? dayWisePredictions.getTodayPrediction() : dayWisePredictions.getYesterdayPrediction());
            }

            if (eventWorkItemMap.containsKey(event.getEventWorkItemUid())) {
                shopReleaseUnit.setCloseOutDescription(eventWorkItemMap.get(event.getEventWorkItemUid()).getCloseoutDescription());
            }

            if (StringUtils.isNotBlank(event.getReferenceUid()) &&
                    shoppingTypeMap.containsKey(eventSupport.getUuidFromString(event.getReferenceUid()))) {
                shopReleaseUnit.setPrimaryShopStatus(shoppingTypeMap
                        .get(eventSupport.getUuidFromString(event.getReferenceUid()))
                        .getShoppingTypeCode());
            }

            // Setting Event Description
            shopReleaseUnit.setEventDescription(event.getEventDescription());
            shopReleaseUnitDtoList.add(shopReleaseUnit);
        }

    }

    private Map<UUID, List<EventWorkItem>> generateTurnoverCommentsMap(Map<Long, Event> eventMap) {
        return eventWorkItemRepository
                .searchByEventUuidsAndWorkItemDescriptionLike(eventMap.keySet(), TURN_OVER_COMMENT).stream()
                .collect(Collectors.groupingBy(eventWorkItem -> eventWorkItem.getEvent().getUuid()));
    }

    private Map<Long, List<EventWorkItemMetaTags>> generatePredictionWorkItemMetaTagsMap(Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap, Set<Long> eventWorkItemIds) {
        List<EventWorkItemMetaTags> predictionEventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findByEventWorkItem_EventWorkItemIdInAndMetaTagCodeUuidInAndStatusEqualsAndDeletedOrderByLastUpdatedDate(
                        eventWorkItemIds, predictMetaTagCodesMap.keySet(), StatusList.Active.name(), false);

        return predictionEventWorkItemMetaTags.stream()
                .collect(Collectors.groupingBy(eventWorkItemMetaTags -> eventWorkItemMetaTags.getEventWorkItem().getEventWorkItemId()));
    }

    private Map<Long, EventWorkItem> generateEventWorkItemMapUsingIds(Set<Long> eventWorkItemIds) {
        return eventWorkItemRepository.findAllByEventWorkItemIdIn(eventWorkItemIds).stream().collect(
                Collectors.toMap(EventWorkItem::getEventWorkItemId, Function.identity()));
    }

    private Set<EventDto> prepareEventsForMorningShopReport(Set<Event> events, Set<Long> eventWorkItemIds, Map<Long, Event> eventMap, Set<UUID> referenceUuids) {
        Set<EventDto> eventDtos = new HashSet<>();
        for (Event event : events) {
            eventWorkItemIds.add(event.getEventWorkItemId());
            eventMap.put(event.getEventId(), event);
            if (Objects.nonNull(event.getReferenceId())) {
                referenceUuids.add(event.getReferenceId());
            }
            eventDtos.add(eventSupport.mapEventToEventDto(event));
        }
        return eventDtos;
    }

    private String dwellTimeCalculation(Date eventDate) {

        double hours = (new Date().getTime() - eventDate.getTime()) / ONE_HOUR_MILLISECONDS;
        if(hours > 24) {
            double days = hours / 24;
            return eventsUtils.round(days, 2)+" D";
        }
        return eventsUtils.round(hours, 2)+" H";
    }

    private List<ShoppingTypeWorkItem> getPrimaryShoppingTypeWorkItems(EventDto event, Map<Long, EventWorkItem> eventWorkItemMap) {
        Long eventWorkItemUid = event.getEventWorkItemUid();
        if(Objects.nonNull(eventWorkItemUid)) {
        List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository
                .findAllByReferenceId(eventWorkItemMap.get(eventWorkItemUid).getUuid());
        List<ShoppingTypeWorkItem> primaryShoppingTypeWorkItems = shoppingTypeWorkItems.stream().filter(
                shoppingTypeWorkItem -> shoppingTypeWorkItem.getShoppingType().getIsPrimary()).collect(Collectors.toList());
        return primaryShoppingTypeWorkItems;
        } else {
            return Collections.emptyList();
        }
    }

    private DayWisePredictionsDto buildPredictions(List<EventWorkItemMetaTags> eventWorkItemMetaTags, Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap) {
        DayWisePredictionsDto dayWisePredictions = new DayWisePredictionsDto();
        Date currentDate = new Date();
        Date yesterdayDate = new Date(currentDate.getTime() - Duration.ofDays(1).toMillis());
        for (EventWorkItemMetaTags metaTag : eventWorkItemMetaTags) {
            Date createdDate = metaTag.getCreatedDate();
            PredictionsDto prediction = getPrediction(predictMetaTagCodesMap, metaTag);
            if (DateUtils.isSameDay(createdDate, currentDate)) {
                dayWisePredictions.setTodayPrediction(prediction);
            } else if (DateUtils.isSameDay(createdDate, yesterdayDate)) {
                dayWisePredictions.setYesterdayPrediction(prediction);
            }
        }
        return dayWisePredictions;
    }

    private static PredictionsDto getPrediction(Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap, EventWorkItemMetaTags eventWorkItemMetaTag) {
        MetaTagCodeDto metaTagCodeDto = predictMetaTagCodesMap.get(eventWorkItemMetaTag.getMetaTagCodeUuid());
        PredictionsDto prediction = new PredictionsDto();
        switch (metaTagCodeDto.getCode()) {
            case 1 -> prediction.setTodayPrediction(true);
            case 2 -> prediction.setTodayPossible(true);
            case 3 -> prediction.setTomorrowPrediction(true);
            default -> prediction.setTomorrowPossible(true);
        }
        return prediction;
    }

    /**
     * Prepare ShoppingEventInformationDto
     *
     * @param unitId UnitId
     * @return ShoppingEventInformationDto
     */
    public ShoppingEventInformationDto getShoppingEventInformation(String unitId) {

        ShoppingEventInformationDto shoppingEventInformationDto = new ShoppingEventInformationDto();
        shoppingEventInformationDto.setUnitId(unitId);
        Event event = eventsSupport.fetchEventByUnitId(unitId);

        // Set EventWorkItemDto to ShoppingEventInformationDto
        List<EventWorkItem> eventWorkItems = eventsSupport.fetchShoppingEventWorkItemsByUnitId(event);
        List<EventWorkItemDto> eventWorkItemDtoList = eventWorkItems.stream()
                .map(eventWorkItem -> eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItem)).collect(Collectors.toList());
        shoppingEventInformationDto.setEventWorkItems(eventWorkItemDtoList);

        // Set EventDescription to ShoppingEventInformationDto
        shoppingEventInformationDto.setShoppingDescription(event.getEventDescription());

        // Set EventDate to ShoppingEventInformationDto
        shoppingEventInformationDto.setShoppingDateTime(event.getEventDate());

        // Set EventComment to ShoppingEventInformationDto
        EventCommentsDto eventComment = getTurnoverEventComment(eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId()));
        if (Objects.nonNull(eventComment)) {
            shoppingEventInformationDto.setTurnoverComment(eventComment.getCommentText());
        }

        // Set ShoppingType to ShoppingEventInformationDto
        ShoppingTypeDto shoppingType = getShoppingType(event.getEventType());
        if (Objects.nonNull(shoppingType)) {
            shoppingEventInformationDto.setShoppingType(shoppingType.getShoppingTypeDescription());
        }

        return shoppingEventInformationDto;
    }

    public Set<EventDto> getShoppingEventsByCloseOutLocation(UUID closeOutLocationUuid) {

        Set<Event> events = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatus(
                closeOutLocationUuid, WORK_ITEM_CODE_SH, StatusList.SHOPPED.name());

        return events.stream().map(event -> eventSupport.mapEventToEventDto(event)).collect(Collectors.toSet());
    }

    public Set<EventDto> getReleasedEventsByCloseOutLocation(UUID closeOutLocationUuid) {

        Set<Event> events = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventCloseDate(
                closeOutLocationUuid, WORK_ITEM_CODE_SH, StatusList.CLOSED.name(),
                new Date(new Date().getTime() - TWENTY_FOUR_HOURS_MILLISECONDS));

        return events.stream()
                .map(event -> eventSupport.mapEventToEventDto(event))
                .collect(Collectors.toSet());
    }

    public Set<TurnOverReportDto> getTurnOverReportForReleasedEventsByCloseOutLocation(UUID closeOutLocationUuid, boolean releasedFlag) {

        Set<Event> events;

        if(releasedFlag) {
            events = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventCloseDate(
                    closeOutLocationUuid, WORK_ITEM_CODE_SH, StatusList.CLOSED.name(),
                    new Date(new Date().getTime() - TWENTY_FOUR_HOURS_MILLISECONDS));
        } else {
            events = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatus(
                    closeOutLocationUuid, WORK_ITEM_CODE_SH, StatusList.SHOPPED.name());
        }
        List<UUID> shoppingEventUUIDs = new ArrayList<>();
        Set<Long> shoppingWorkItemSet = new HashSet<>();
        Set<UUID> shoppingTypeReferenceIds = new HashSet<>();
        Map<String, Set<UUID>> shoppingTypeEventMap = new HashMap<>();
        Set<EventDto> eventDtoSet = events.stream()
                .map(event -> {
                    UUID eventUuid = event.getUuid();
                    shoppingEventUUIDs.add(eventUuid);
                    shoppingWorkItemSet.add(event.getEventWorkItemId());
                    shoppingTypeReferenceIds.add(event.getReferenceId());
                    if(shoppingTypeEventMap.containsKey(eventUuid.toString())) {
                        shoppingTypeEventMap.get(eventUuid.toString()).add(event.getReferenceId());
                    } else if(Objects.nonNull(event.getReferenceId())){
                        shoppingTypeEventMap.put(eventUuid.toString(), new HashSet<>(Set.of(event.getReferenceId())));
                    }

                    return eventSupport.mapEventToEventDto(event);
                })
                .collect(Collectors.toSet());
        // Fetch work items and comments and parts
        Map<String, List<EventWorkItemDto>> workItemsMap = eventWorkItemSupport.mapWorkItemsByShoppingEvent(shoppingEventUUIDs);
        List<UUID> workItemUuids = new ArrayList<>();
        List<Long> workItemIds = new ArrayList<>();

        workItemsMap.values().stream().flatMap(Collection::stream).forEach(
                eventWorkItemDto -> {
                    if(Objects.nonNull(eventWorkItemDto.getEvent()) && StringUtils.isNotBlank(eventWorkItemDto.getEvent().getReferenceUid())) {
                        shoppingTypeReferenceIds.add(eventSupport.getUuidFromString(eventWorkItemDto.getEvent().getReferenceUid()));
                        String eventUuid = eventWorkItemDto.getShoppingEvent().getUuid();
                        if(shoppingTypeEventMap.containsKey(eventUuid)) {
                            shoppingTypeEventMap.get(eventUuid).add(eventSupport.getUuidFromString(eventWorkItemDto.getEvent().getReferenceUid()));
                        } else {
                            shoppingTypeEventMap.put(eventUuid, new HashSet<>(Set.of(eventSupport.getUuidFromString(eventWorkItemDto.getEvent().getReferenceUid()))));
                        }
                    }
                    workItemUuids.add(eventSupport.getUuidFromString(eventWorkItemDto.getUuid()));
                    workItemIds.add(eventWorkItemDto.getEventWorkItemId());
                });
        Map<String, ShoppingTypeDto> shoppingTypeDtoMap = shoppingTypeRepository.findAllByUuidIn(shoppingTypeReferenceIds)
                .stream().map(shoppingType -> shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType)).collect(
                        Collectors.toMap(ShoppingTypeDto::getUuid, Function.identity()));

        Map<UUID, List<EventComments>> workItemCommentsMap = eventCommentsRepository
                .findByEventWorkItem_UuidInAndStatusEquals(workItemUuids, StatusList.Active.name()).stream().collect
                        (groupingBy(eventComments -> eventComments.getEventWorkItem().getUuid()));
        Map<UUID, List<EventParts>> workItemPartsMap = eventPartsRepository
                .findByEventWorkItem_EventWorkItemIdInAndStatusEquals(workItemIds, StatusList.Active.name()).stream().collect
                        (groupingBy(eventParts -> eventParts.getEventWorkItem().getUuid()));
        Map<UUID, List<EventWorkItemMetaTags>> workItemMetaTagsMap = eventWorkItemMetaTagsRepository
                .findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(workItemIds, StatusList.Active.name(),
                        false).stream().collect(Collectors.groupingBy(eventWorkItemMetaTags -> eventWorkItemMetaTags
                        .getEventWorkItem().getUuid()));
        //Fetch shopping types for shopped events
        //List<UUID> shoppingWorkItemUuids = new ArrayList<>();
        //Map<Long, UUID> workItemUuidMap = new HashMap<>();
        Map<Long, EventWorkItem> shoppingWorkItemsMap = new HashMap<>();
        List<EventWorkItem> shoppingWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(shoppingWorkItemSet);
        shoppingWorkItems.forEach(shoppingWorkItem -> {
            //shoppingWorkItemUuids.add(shoppingWorkItem.getUuid());
            //workItemUuidMap.put(shoppingWorkItem.getEventWorkItemId(), shoppingWorkItem.getUuid());
            shoppingWorkItemsMap.put(shoppingWorkItem.getEventWorkItemId(), shoppingWorkItem);
        });
        /*Map<UUID, List<ShoppingTypeWorkItem>> shoppingTypeWorkItemsMap = shoppingTypeWorkItemRepository
                .findAllByReferenceIdIn(shoppingWorkItemUuids).stream().collect(Collectors.groupingBy(ShoppingTypeWorkItem::getReferenceId));*/


        List<MetaTagCodeDto> metaTagCodes = eventsSupport.getAllMetaTagCodes();
        Map<String, MetaTagCodeDto> metaTagCodeDtoMap = metaTagCodes.stream().collect(
                Collectors.toMap(MetaTagCodeDto::getUuid, Function.identity()));

        Set<TurnOverReportDto> turnOverReportDtoSet = new HashSet<>();

        List<EventUnitIdDto> eventUnitIdDtoSet = eventsSupport.getEventUnitIds(eventDtoSet);

        eventUnitIdDtoSet.forEach(eventUnitId -> {
            List<TurnOverWorkItemDto> turnOverWorkItemDtoList = new ArrayList<>();
            EventDto event = eventUnitId.getEvent();
            if(workItemsMap.containsKey(event.getUuid())) {
                List<EventWorkItemDto> eventWorkItemDtoList = workItemsMap.get(event.getUuid());
                eventWorkItemDtoList.forEach(eventWorkItem -> {
                    turnOverWorkItemDtoList.add(buildTurnOverWorkItem
                            (workItemPartsMap, workItemCommentsMap, workItemMetaTagsMap, metaTagCodeDtoMap, eventWorkItem));
                });
            }

            TurnOverReportDto turnOverReportDto = new TurnOverReportDto();
            turnOverReportDto.setEvent(event);
            turnOverReportDto.setTurnOverWorkItems(turnOverWorkItemDtoList);
            if(Objects.nonNull(event.getEventWorkItemUid()) && shoppingWorkItemsMap.containsKey(event.getEventWorkItemUid())) {
                turnOverReportDto.setCloseOutDescription(shoppingWorkItemsMap.get(event.getEventWorkItemUid()).getCloseoutDescription());
            }
            turnOverReportDto.setCloseOutLocation(eventUnitId.getCloseOutLocation());
            turnOverReportDto.setUnitInfo(eventUnitId.getUnitInfo());
            turnOverReportDto.setShoppingTypes(new ArrayList<>());
            if(shoppingWorkItemsMap.containsKey(event.getEventWorkItemUid())) {
                turnOverReportDto.setCloseOutDescription(shoppingWorkItemsMap.get(event.getEventWorkItemUid()).getCloseoutDescription());
            }

            /*if(workItemUuidMap.containsKey(event.getEventWorkItemUid())) {
                UUID shoppingWorkItemUuid = workItemUuidMap.get(event.getEventWorkItemUid());
                if(shoppingTypeWorkItemsMap.containsKey(shoppingWorkItemUuid)) {
                    List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemsMap.get(shoppingWorkItemUuid);
                    List<ShoppingTypeDto> shoppingTypeDtoList = shoppingTypeWorkItems.stream().map(shoppingTypeWorkItem -> eventSupport
                            .mapShoppingTypeToShoppingTypeDto(shoppingTypeWorkItem.getShoppingType())).collect(Collectors.toList());

                    turnOverReportDto.setShoppingTypes(shoppingTypeDtoList);
                }
            }*/

            if(shoppingTypeEventMap.containsKey(event.getUuid())) {
                Set<UUID> shoppingTypeUuidSet = shoppingTypeEventMap.get(event.getUuid());
                turnOverReportDto.getShoppingTypes().addAll(shoppingTypeUuidSet.stream().map(uuid ->
                        shoppingTypeDtoMap.get(uuid.toString())).filter(Objects::nonNull).collect(Collectors.toList()));
            }

            turnOverReportDtoSet.add(turnOverReportDto);
        });

        return turnOverReportDtoSet;
    }

    private TurnOverWorkItemDto buildTurnOverWorkItem(Map<UUID, List<EventParts>> workItemPartsMap, Map<UUID,
            List<EventComments>> eventCommentsMap, Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap,
                                                      Map<String, MetaTagCodeDto> metaTagCodeDtoMap,
                                                      EventWorkItemDto eventWorkItemDto) {
        TurnOverWorkItemDto turnOverWorkItem = new TurnOverWorkItemDto();
        UUID eventWorkItemUuid = eventSupport.getUuidFromString(eventWorkItemDto.getUuid());
        if(workItemPartsMap.containsKey(eventWorkItemUuid)) {
            List<EventPartsDto> eventPartsDtoList = workItemPartsMap.get(eventWorkItemUuid).stream().map
                    (part -> eventPartsSupport.mapEventPartsToEventPartsDto(part)).collect(Collectors.toList());

            turnOverWorkItem.setEventParts(eventPartsDtoList);
        }
        if(eventCommentsMap.containsKey(eventWorkItemUuid)) {
            List<EventCommentsDto> eventCommentsDtoList = eventCommentsMap.get(eventWorkItemUuid).stream().map
                    (comment -> eventCommentsSupport.mapEventCommentsToEventCommentsDto(comment)).collect(Collectors.toList());

            turnOverWorkItem.setEventComments(eventCommentsDtoList);
        }
        if(eventWorkItemMetaTagsMap.containsKey(eventWorkItemUuid)) {
            List<TurnOverWorkItemMetatagsDto> eventWorkItemMetaTagsDtoList = new ArrayList<>();
            eventWorkItemMetaTagsMap.get(eventWorkItemUuid).forEach(eventWorkItemMetaTag -> {
                if(metaTagCodeDtoMap.containsKey(eventSupport.getStringFromUuid(eventWorkItemMetaTag.getMetaTagCodeUuid()))) {
                    eventWorkItemMetaTagsDtoList.add(metaTagCodeSupport
                            .mapEventWorkItemMetaTagsToTurnOverWorkItemMetatagsDto(eventWorkItemMetaTag, metaTagCodeDtoMap));
                }
            });

            turnOverWorkItem.setEventWorkItemMetaTags(eventWorkItemMetaTagsDtoList);
        }

        turnOverWorkItem.setEventWorkItem(eventWorkItemDto);

        return turnOverWorkItem;
    }

    public EventDto deleteByUuid(@NonNull final String uuid) {

        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(event)) {
            event.setDeleted(true);
            event.setStatus(StatusList.InActive.name());

            EventDto mappedEvent = eventSupport.mapEventToEventDto(eventRepository.save(event));

            return mappedEvent;
        }
        throw new ResourceNotFoundException(String.format(EVENT_NOT_AVAILABLE, uuid));
    }

    /**
     * Add UnitToShopLocation
     *
     * @param unitToShopLocationDto UnitToShopLocationDto
     */
    public List<EventDto> addUnitToShopLocation(UnitToShopLocationDto unitToShopLocationDto, boolean transferUnitFlag) {

        if (Objects.nonNull(unitToShopLocationDto.getEventDto())) {

            EventType shoppingEventType = eventTypeRepository.findByEventTypeCode(EVENT_TYPE_CODE_SHOPPING);

            if (!StringUtils.equals(shoppingEventType.getEventTypeCode(), unitToShopLocationDto.getEventDto()
                    .getEventType().getEventTypeCode()) &&
                    !StringUtils.equals(eventSupport.getStringFromUuid(shoppingEventType.getUuid()), unitToShopLocationDto
                            .getEventDto().getEventType().getUuid())) {
                throw new ResourceNotFoundException(EVENT_TYPE_SHOULD_BE_SHOPPING);
            }

            List<EventDto> responseEventDtoList = new ArrayList<>();

            // Fetch events with asset_uuid and status SHOPPED/OPEN
            List<Event> events = fetchShoppedOrOpenEventsByAsset(unitToShopLocationDto.getEventDto().getAssetUuid());

            // Check if there are any SHOPPING type events
            List<Event> filteredEvents = events.stream().filter(event ->
                    StringUtils.equals(EVENT_TYPE_CODE_SHOPPING, event.getEventType().getEventTypeCode())).collect(Collectors.toList());

            if (CollectionUtils.isEmpty(filteredEvents)) {
                Event existingEvent = eventSupport.mapEventDtoToEvent(unitToShopLocationDto.getEventDto());
                //TODO: Need to update reference_id

                // Update shopped details
                existingEvent.setStatus(StatusList.SHOPPED.name());
                existingEvent.setEventDate(unitToShopLocationDto.getShoppedDateTime());
                existingEvent.setEventDescription(unitToShopLocationDto.getShoppingDescription());

                // Get ShopLocation details from MasterData service
                ShopLocationDto shopLocationDetails = eventsSupport.getShopLocationDetails(unitToShopLocationDto.getShopLocationUuid());
                if (Objects.nonNull(shopLocationDetails)) {
                    existingEvent.setEventLocation(shopLocationDetails.getName());
                }

                // Check for ShoppingEvent
                checkIfCreatingAnotherShoppingEvent(existingEvent);

                // Save shopped event
                Event shoppedEvent = eventRepository.save(existingEvent);

                // Fetch eventWorkItems associated with event
                if (Objects.nonNull(unitToShopLocationDto.getEventDto().getEventWorkItem())) {

                    List<ShoppingType> shoppingTypes = unitToShopLocationDto.getShoppingTypeList().stream().map(
                            shoppingTypeDto -> shoppingTypeRepository.findByUuid(eventSupport.getUuidFromString(
                                    shoppingTypeDto.getUuid()))).collect(Collectors.toList());

                    ShoppingType primaryShoppingType = shoppingTypes.stream().filter(shoppingType -> shoppingType.getIsPrimary()).findFirst().get();

                    // Create EventWorkItem
                    shoppedEvent.setReferenceId(primaryShoppingType.getUuid());
                    EventWorkItem savedEventWorkItem = eventWorkItemRepository.save(createEventWorkItemForShopping(unitToShopLocationDto,
                            shoppedEvent, WORK_ITEM_TYPE_CODE_SH, unitToShopLocationDto.getShoppingDescription()));

                    // Update EventWorkItem to Event
                    shoppedEvent.setEventWorkItemId(savedEventWorkItem.getEventWorkItemId());
                    eventRepository.save(shoppedEvent);
                    //shoppingTypes.remove(primaryShoppingType);

                    // Create EventWorkItem For Turnover comments
                    EventWorkItem turnoverEventWorkItem = createEventWorkItemForShopping(
                            unitToShopLocationDto, shoppedEvent, WORK_ITEM_TYPE_CODE_ST, TURN_OVER_COMMENT);
                    turnoverEventWorkItem.setCloseoutDescription(TURN_OVER_COMMENT);
                    turnoverEventWorkItem.setCloseoutDate(shoppedEvent.getCreatedDate());
                    turnoverEventWorkItem.setStatus(StatusList.CLOSED.name());

                    eventWorkItemRepository.save(turnoverEventWorkItem);

                    // Create event work item meta tags
                    if (CollectionUtils.isNotEmpty(unitToShopLocationDto.getEventDto().getEventWorkItemMetaTags())) {
                        EventWorkItemDto createdEventWorkItemDto = EventWorkItemDto.builder().build();
                        createdEventWorkItemDto.setUuid(eventSupport.getStringFromUuid(savedEventWorkItem.getUuid()));
                        unitToShopLocationDto.getEventDto().getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> eventWorkItemMetaTagsDto
                                .setEventWorkItem(createdEventWorkItemDto));
                        eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(unitToShopLocationDto.getEventDto().getEventWorkItemMetaTags());
                    }


                    // Create ShoppingTypeWorkItem (should not create shopping type work item but set event work item reference id with shopping type id)
                    /*createShoppingTypeWorkItem(shoppingTypes, savedEventWorkItem.getUuid()
                            , unitToShopLocationDto.getShoppingDescription());*/

                    // Convert Event to EventDTO and ADD to response
                    EventDto shoppedEventDto = eventSupport.mapEventToEventDto(shoppedEvent);
                    shoppedEventDto.setEventWorkItem(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(savedEventWorkItem));
                    responseEventDtoList.add(shoppedEventDto);

                    // Get OpenWorkItemsToAssociateToShopping
                    List<EventWorkItem> openWorkItemsToAssociateToShopping =
                            getOpenWorkItemsToAssociateToShopping(unitToShopLocationDto.getShoppedDateTime(), events);
                    if (CollectionUtils.isNotEmpty(openWorkItemsToAssociateToShopping)) {
                        // Fetching the workitems of type "MD", "SI", "PC", "FT" instead of only "MD" and filtering them
                        List<EventWorkItem> modificationEventWorkItems = openWorkItemsToAssociateToShopping.stream()
                                .filter(eventWorkItem -> StringUtils.equalsAny(eventWorkItem.getWorkItemType()
                                        .getWorkItemCode(), WORK_ITEM_CODES_MODS)).collect(Collectors.toList());
                        if (CollectionUtils.isNotEmpty(modificationEventWorkItems)) {
                            filteringWorkItemsByShoppingType(openWorkItemsToAssociateToShopping,
                                    modificationEventWorkItems, shoppingTypes);
                        }
                        openWorkItemsToAssociateToShopping.forEach(openEventWorkItem -> {
                            // Update shopped details
                            openEventWorkItem.setShoppingEvent(shoppedEvent);
                            openEventWorkItem.setWorkItemDate(unitToShopLocationDto.getShoppedDateTime());
                            openEventWorkItem.setCreatedDate(shoppedEvent.getEventDate());
                            openEventWorkItem.setLastUpdatedDate(shoppedEvent.getEventDate());
                            openEventWorkItem.setCreatedBy(shoppedEvent.getCreatedBy());
                            openEventWorkItem.setLastUpdatedBy(shoppedEvent.getCreatedBy());

                            eventWorkItemRepository.save(openEventWorkItem);
                        });
                    }

                    //Set Standard Tasks and Scheduled or Unscheduled events
                    shoppingTypes.forEach(shoppingType -> {
                        setStandardTasks(unitToShopLocationDto, shoppingType, shoppedEvent);
                        createScheduledOrUnscheduledEvents(unitToShopLocationDto, shoppingType, existingEvent,
                                shoppedEvent, responseEventDtoList, openWorkItemsToAssociateToShopping);
                    });

                    // Update DSF events if it is there and if it is not a transfer unit
                    if(!transferUnitFlag) {
                        reOpenDSFEvent(unitToShopLocationDto);
                    }
                    // Bad Actor Scenario
                    // Fetch Asset Owner matching
                    Set<AssetOwnerDto> assetOwnerDtoSet = eventsSupport.fetchAssetOwnersByAssetUuids(Set.of(
                            shoppedEvent.getAssetUuid()));

                    boolean badActorFlag = false;
                    Date startDate;
                    if(validateOrganizationForBadActorScenario(assetOwnerDtoSet)) { //BNSF, KCS, KCSM, CP
                        startDate = new Date(shoppedEvent.getEventDate().getTime() - (BAD_ACTOR_TIME_PERIOD_90 * TWENTY_FOUR_HOURS_MILLISECONDS));
                        badActorFlag=true;
                    } else {
                        startDate = new Date(shoppedEvent.getEventDate().getTime() - (BAD_ACTOR_TIME_PERIOD_60 * TWENTY_FOUR_HOURS_MILLISECONDS));
                    }
                    List<Event> pastEvents = eventRepository.findAllByAssetUuidAndEventDateBetweenAndEventType_EventTypeCodeInAndStatusIsNotAndDeleted(
                            shoppedEvent.getAssetUuid(), startDate, shoppedEvent.getEventDate(), BAD_ACTOR_EVENT_TYPES, StatusList.InActive.name(), false);

                    if(badActorFlag && pastEvents.size() >= 3) {
                        createBadActorWorkItem(shoppedEvent, unitToShopLocationDto);
                    } else if(!badActorFlag && pastEvents.size() >= 2) {
                        createBadActorWorkItem(shoppedEvent, unitToShopLocationDto);
                    }

                    return responseEventDtoList;
                }
                throw new ResourceNotFoundException(EVENT_WORK_ITEM_MANDATORY);
            }
            throw new ResourceNotFoundException(UNIT_IS_ALREADY_SHOPPED);
        }
        throw new ResourceNotFoundException(EVENT_MANDATORY);
    }

    private boolean validateOrganizationForBadActorScenario(Set<AssetOwnerDto> assetOwnerDtoSet) {
        if(CollectionUtils.isNotEmpty(assetOwnerDtoSet)) {
            AssetOwnerDto assetOwnerDto = assetOwnerDtoSet.stream().findFirst().get();
            if(ObjectUtils.isNotEmpty(assetOwnerDto.getOwnerOrganization())) {
                return StringUtils.equalsAny(assetOwnerDto.getOwnerOrganization().getOrgCode(), BAD_ACTOR_ORG_CODES);
            } else if (ObjectUtils.isNotEmpty(assetOwnerDto.getOperatorOrganization())) {
                return StringUtils.equalsAny(assetOwnerDto.getOperatorOrganization().getOrgCode(), BAD_ACTOR_ORG_CODES);
            }
        }
        return false;
    }

    private void createBadActorWorkItem(Event shoppedEvent, UnitToShopLocationDto unitToShopLocationDto) {
        eventWorkItemRepository.save(createEventWorkItemForShopping(
                unitToShopLocationDto, shoppedEvent, WORK_ITEM_TYPE_CODE_BA,
                unitToShopLocationDto.getShoppingDescription()));
    }
    private void filteringWorkItemsByShoppingType(List<EventWorkItem> openWorkItemsToAssociateToShopping, List<EventWorkItem> modificationEventWorkItems, List<ShoppingType> shoppingTypes) {
        openWorkItemsToAssociateToShopping.removeAll(modificationEventWorkItems);
        if(CollectionUtils.isNotEmpty(modificationEventWorkItems)) {
            List<UUID> modificationReferenceUuidList = new ArrayList<>();
            modificationEventWorkItems.forEach(eventWorkItem -> {
                if(StringUtils.equalsAnyIgnoreCase(eventWorkItem.getWorkItemType().getWorkItemCode(), WORK_ITEM_CODES_MODS) &&
                        Objects.nonNull(eventWorkItem.getEvent()) && Objects.nonNull(eventWorkItem.getEvent().getReferenceId())) {
                    modificationReferenceUuidList.add(eventWorkItem.getEvent().getReferenceId());
                }
            });
            List<EventWorkItem> closedEventWorkItems = eventWorkItemRepository
                    .findByReferenceIdInAndStatusIgnoreCase(modificationReferenceUuidList, StatusList.CLOSED.name());
            Map<UUID, List<EventWorkItem>> referenceClosedWorkItemsMap = closedEventWorkItems.stream().collect(
                    groupingBy(EventWorkItem::getReferenceId));
            List<Modification> modificationList = modificationRepository.findAllByUuidInAndStatus(
                    modificationReferenceUuidList, StatusList.Active.name());
            Map<UUID, Modification> modificationMap = modificationList.stream().collect(Collectors.toMap(
                    Modification::getUuid, Function.identity()));


            modificationEventWorkItems.forEach(modificationEventWorkItem -> {
                if (Objects.nonNull(modificationEventWorkItem.getEvent()) && Objects.nonNull(modificationEventWorkItem.getEvent().getReferenceId())) {

                    Modification modification = modificationMap.get(modificationEventWorkItem.getEvent().getReferenceId());

                    if(Objects.nonNull(modification)) {
                        if (!StringUtils.equalsIgnoreCase(modificationEventWorkItem.getWorkItemType().getWorkItemCode(),
                                WORK_ITEM_CODE_MD) && Objects.nonNull(modification.getModificationMetricValue())) {

                            Date currentDate = new Date();
                            if (referenceClosedWorkItemsMap.containsKey(modification.getUuid())) {
                                List<EventWorkItem> closedEventWorkItemList = referenceClosedWorkItemsMap.get(
                                        modification.getUuid());
                                Date closeoutDate = closedEventWorkItemList.stream().max(Comparator.comparing(
                                        EventWorkItem::getCloseoutDate)).get().getCloseoutDate();
                                int days = eventsUtils.daysBetween(closeoutDate, currentDate);
                                if (modification.getModificationMetricValue() <= days) {
                                    filterWithShoppingTypes(openWorkItemsToAssociateToShopping, shoppingTypes, modificationEventWorkItem);
                                }
                            } /*else {
                                int days = eventsUtils.daysBetween(modification.getCreatedDate(), currentDate);
                                if (modification.getModificationMetricValue() <= days) {
                                    filterWithShoppingTypes(openWorkItemsToAssociateToShopping, shoppingTypes, modificationEventWorkItem);
                                }
                            }*/ else {
                                filterWithShoppingTypes(openWorkItemsToAssociateToShopping, shoppingTypes, modificationEventWorkItem);
                            }
                        } else {
                            filterWithShoppingTypes(openWorkItemsToAssociateToShopping, shoppingTypes, modificationEventWorkItem);
                        }
                    }
                }
            });
        }
    }

    /**
     * Create Events for the assets with modification
     *
     * @param modificationAssetDto
     */
    public void createEventByModifications(ModificationAssetDto modificationAssetDto) {
        ModificationDto modificationDto = modificationAssetDto.getModification();

        // Check if ModificationDto is NULL
        if (ObjectUtils.isEmpty(modificationDto)) {
            throw new ResourceNotFoundException(MODIFICATION_MANDATORY);
        }

        // Validate ModificationType
        ModificationType modificationType = eventsSupport.validateAndGetModificationType(modificationDto);

        // Check if ModificationType is ACTIVE
        if (!StringUtils.equals(modificationType.getStatus(), StatusList.Active.name())) {
            throw new ResourceNotFoundException(MODIFICATION_TYPE_STATUS_SHOULD_BE_ACTIVE);
        }

        // WorkItemType
        WorkItemType modificationWorkItemType = workItemTypeSupport
                .validateAndGetWorkItemTypeByCode(WORK_ITEM_CODE_MD);
        WorkItemTypeDto workItemTypeDto = workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(modificationWorkItemType);

        // EventType
        EventType modificationEventType = eventTypeRepository.findByEventTypeCode(EVENT_TYPE_CODE_MODIFICATION);

        if (ObjectUtils.isNotEmpty(modificationType.getNumberTemplate()) && modificationType.getNumberTemplate().matches(UUID_REGEX)) {
            EventType eventType = eventTypeRepository.findByUuid(eventSupport.getUuidFromString(modificationType.getNumberTemplate()));
            if (ObjectUtils.isNotEmpty(eventType)) {
                modificationEventType = eventType;
                modificationWorkItemType = eventType.getWorkItemType();
                workItemTypeDto = workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(modificationWorkItemType);
            }
        }

        EventType finalEventType = modificationEventType;
        WorkItemType finalWorkItemType = modificationWorkItemType;
        WorkItemTypeDto finalWorkItemTypeDto = workItemTypeDto;

        modificationAssetDto.getAssetUuid().forEach(assetUuid -> {
            EventDto eventDto = prepareEventDtoFromModificationAsset(assetUuid, modificationDto, finalEventType);
            // remove create event and split the above method to create n eventDto, workItems, comments. once they are created, save all and
            // for each event -> set that to workItem, now save all workItems, now for each workItem -> set that to comment and save all comments.
            //eventsList.add(createEvent(eventDto));
            //eventsList.add(eventDto);
            // As the work item and comments are same it can be passed directly
            //eventsList.add(eventSupport.createEventsForModification(eventDto, modificationEventType, modificationWorkItem, modificationWorkItemType, modificationComment));
            EventWorkItem modificationWorkItem = eventWorkItemSupport
                    .mapEventWorkItemDtoToEventWorkItem(prepareEventWorkItemForModification(modificationDto, finalWorkItemTypeDto));
            EventComments modificationComment = eventCommentsSupport
                    .mapEventCommentsDtoToEventComments(prepareEventCommentsForModification(modificationDto));

            eventSupport.createEventsForModification(eventDto, finalEventType, modificationWorkItem,
                    finalWorkItemType, modificationComment);
        });
    }

    /**
     * Updated Event by Modification
     *
     * @param modificationId ModificationId
     * @return List of Events
     */
    public List<EventDto> updateEventByModification(String modificationId) {

        List<EventDto> eventDtoList = new ArrayList<>();

        // Check modificationId is null/empty
        if (StringUtils.isBlank(modificationId)) {
            throw new ResourceNotFoundException(MODIFICATION_UUID_MANDATORY);
        }

        // Fetch modification using modificationId
        Modification modification = modificationRepository.findByUuid(eventSupport.getUuidFromString(modificationId));

        // Check if modification is not null
        if (Objects.isNull(modification)) {
            throw new ResourceNotFoundException(String.format(MODIFICATION_IS_NOT_AVAILABLE, modificationId));
        }

        // Fetch events by ReferenceId and Status
        List<Event> eventsByReferenceIdAndStatus = eventRepository.findByReferenceIdAndStatus(eventSupport
                .getUuidFromString(modificationId));

        if (CollectionUtils.isNotEmpty(eventsByReferenceIdAndStatus)) {
            eventsByReferenceIdAndStatus.forEach(event -> {

                // Update event description with modificationTitle
                event.setEventDescription(modification.getModificationTitle());

                // Saved update event
                Event updatedEvent = eventRepository.save(event);

                // Convert updated event to eventDto and add to list
                eventDtoList.add(eventSupport.mapEventToEventDto(updatedEvent));

                // Fetch WorkItems by event
                List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByEvent(event);

                eventWorkItems.forEach(eventWorkItem -> {

                    // Update WorkItem description with modificationTitle
                    eventWorkItem.setWorkItemDescription(modification.getModificationTitle());

                    // Save updated WorkItem
                    eventWorkItemRepository.save(eventWorkItem);
                });

            });
        }

        return eventDtoList;
    }

    /**
     * Remove event for modification
     *
     * @param modificationAssetDto ModificationAssetDto
     * @return List of EventDto
     */
    public List<EventDto> removeEventForModification(ModificationAssetDto modificationAssetDto) {

        List<EventDto> eventsList = new ArrayList<>();
        ModificationDto modificationDto = modificationAssetDto.getModification();
        if (Objects.isNull(modificationDto)) {
            throw new ResourceNotFoundException(MODIFICATION_MANDATORY);
        }

        // Fetch modification using modificationId
        Modification modification = modificationRepository.findByUuid(eventSupport.getUuidFromString(modificationDto.getUuid()));

        // Check if modification is not null
        if (Objects.isNull(modification)) {
            throw new ResourceNotFoundException(String.format(MODIFICATION_IS_NOT_AVAILABLE, modificationDto.getUuid()));
        }

        // Iterate over Assets
        modificationAssetDto.getAssetUuid().forEach(assetUuid -> {

            // Fetch event by AssetUUID
            List<Event> eventList = eventRepository.findByAssetUuidAndReferenceId(eventSupport.getUuidFromString(assetUuid), modification.getUuid());
            eventList.forEach(event -> {

                if (Objects.nonNull(event.getEventWorkItemId())) {
                    EventWorkItem eventWorkItemById = eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId());

                    // Update event details (Deletion flag TRUE, Status INACTIVE)
                    event.setDeleted(true);
                    event.setStatus(StatusList.InActive.name());

                    // Save updated event
                    Event updatedEvent = eventRepository.save(event);

                    // Map Event to EventDto and add to List
                    eventsList.add(eventSupport.mapEventToEventDto(updatedEvent));

                    // If primary workItem is not CLOSED (will update all open workItems deletion flag, status-InActive)
                    if (!StringUtils.equalsIgnoreCase(eventWorkItemById.getStatus(), StatusList.CLOSED.name())) {
                        // Fetch WorkItems by Event and Status (OPEN)
                        List<EventWorkItem> eventWorkItemList = eventWorkItemRepository.findByEventAndStatusIgnoreCase(event, StatusList.OPEN.name());

                        // Iterate over WorkItem
                        eventWorkItemList.forEach(eventWorkItem -> {

                            // Update WorkItem details (Deletion flag TRUE, Status INACTIVE)
                            eventWorkItem.setDeleted(true);
                            eventWorkItem.setStatus(StatusList.InActive.name());

                            // Save updated WorkItem
                            eventWorkItemRepository.save(eventWorkItem);
                        });
                    }
                }
            });
        });
        return eventsList;
    }

    /**
     * Get Event and unit information by modification
     *
     * @return Page of EventUnitIdDto
     */
    public Page<EventUnitIdDto> getEventsByModification(Integer page, Integer size, AssetEventsDto assetEventsDto) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(EVENT_DATE).ascending());
        LinkedHashSet<EventUnitIdDto> eventUnitIdDtos = new LinkedHashSet<>();
        List<EventDto> eventDtoList = new ArrayList<>();
        Page<Event> eventList = new PageImpl<>(Collections.emptyList());
        Map<UUID, UnitInfoDto> unitIdMap = new HashMap<>();

        // Validate modificationUid is not NULL/Empty
        if (StringUtils.isBlank(assetEventsDto.getReferenceId())) {
            throw new ResourceNotFoundException(MODIFICATION_UUID_MANDATORY);
        }

        String unitId = assetEventsDto.getSearchItem();
        String modelCode = assetEventsDto.getModelCode();
        boolean byUnitOrModel = filterByUnitOrModel(unitId, modelCode);
        if(byUnitOrModel) {
            Set<UUID> assetUuids = getAssetsForModification(assetEventsDto);
            if(CollectionUtils.isNotEmpty(assetUuids)) {
                Set<AssetOwnerDto> assetOwnerDtos = eventsSupport.fetchAssetOwnersByAssetUuids(assetUuids);
                Set<AssetOwnerDto> finalAssetOwners = assetOwnerDtos.stream().filter(assetOwnerDto -> {
                    if(ObjectUtils.isNotEmpty(assetOwnerDto.getAsset())) {
                        if(StringUtils.isNotBlank(modelCode) && StringUtils.isNotBlank(unitId)) {
                            if(ObjectUtils.isNotEmpty(assetOwnerDto.getAsset().getModel())) {
                                if(ObjectUtils.isNotEmpty(assetOwnerDto.getUnitId())) {
                                    return ((StringUtils.containsIgnoreCase(assetOwnerDto.getAsset()
                                            .getModel().getModelCode(), modelCode)) && unitIdCheck(unitId, assetOwnerDto));
                                }
                                return StringUtils.containsIgnoreCase(assetOwnerDto.getAsset().getModel().getModelCode(), modelCode);
                            }
                        } else if (StringUtils.isNotBlank(modelCode) && ObjectUtils.isNotEmpty(assetOwnerDto.getAsset().getModel())) {
                            return StringUtils.containsIgnoreCase(assetOwnerDto.getAsset().getModel().getModelCode(), modelCode);
                        }
                        return unitIdCheck(unitId, assetOwnerDto);
                    }
                    return false;
                }).collect(Collectors.toSet());
                unitIdMap.putAll(eventsSupport.getUuidUnitInfoDtoMap(finalAssetOwners));

                // Fetch event by referenceId and matched assets
                eventList = getEventsForModification(assetEventsDto, pageable, unitIdMap.keySet());

                //return new PageImpl<>(eventUnitIdDtos.stream().toList(), eventList.getPageable(), eventList.getTotalElements());
            }
        } else {
            // Fetch event by referenceId
            eventList = getEventsForModification(assetEventsDto, pageable, null);
        }

        if (CollectionUtils.isNotEmpty(eventList.getContent())) {
            Set<UUID> assetUuids = new HashSet<>();
            eventList.getContent().forEach(event -> {

                // Convert event to eventDto
                EventDto eventDto = eventSupport.mapEventToEventDto(event);

                // Fetch EventWorkItem by EventWorkItemId
                EventWorkItem eventWorkItem = eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId());
                if (Objects.nonNull(eventWorkItem)) {
                    eventDto.setEventWorkItem(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventWorkItem));
                }
                assetUuids.add(event.getAssetUuid());
                // Add eventDto to eventDtoList
                eventDtoList.add(eventDto);
            });

            eventUnitIdDtos = eventsSupport.getEventAndUnitInformation(eventDtoList, assetUuids, unitIdMap);
        }
        return new PageImpl<>(eventUnitIdDtos.stream().toList(), eventList.getPageable(), eventList.getTotalElements());
    }

    private static boolean filterByUnitOrModel(String unitId, String modelCode) {
        return StringUtils.isNotBlank(unitId) || StringUtils.isNotBlank(modelCode);
    }

    private static boolean unitIdCheck(String unitId, AssetOwnerDto assetOwnerDto) {
        if(StringUtils.isNotBlank(unitId) && ObjectUtils.isNotEmpty(assetOwnerDto.getUnitId())){
            if (assetOwnerDto.getUnitId().contains(" ")) {
                String[] unit = assetOwnerDto.getUnitId().split(" ", 2);
                String owner = unit[0];
                String unitNumber = unit[1];

                return StringUtils.equalsIgnoreCase(unitNumber, unitId) || StringUtils.containsIgnoreCase(owner,
                        unitId) || StringUtils.equalsIgnoreCase(assetOwnerDto.getUnitId(), unitId);
            } else {
                return StringUtils.equalsIgnoreCase(assetOwnerDto.getUnitId(), unitId);
            }
        }
        return false;
    }

    private Page<Event> getEventsForModification(AssetEventsDto assetEventsDto, Pageable pageable, Set<UUID> assetUuids) {
        Page<Event> eventsPage = eventRepository.findAll(new Specification<Event>() {
            @Override
            public Predicate toPredicate(Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Modification
                predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get("referenceId"), eventSupport.getUuidFromString(assetEventsDto.getReferenceId()))));

                // Search on createdDate (eventDate)
                if (isNotEmpty(assetEventsDto.getEventStartDate()) &&
                        isNotEmpty(assetEventsDto.getEventEndDate())) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.between(root.get("createdDate"),
                            assetEventsDto.getEventStartDate(), assetEventsDto.getEventEndDate())));
                }

                // Search on eventCloseDate (eventCloseDate)
                if (isNotEmpty(assetEventsDto.getEventCloseStartDate()) &&
                        isNotEmpty(assetEventsDto.getEventCloseEndDate())) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.between(root.get("eventCloseDate"),
                            assetEventsDto.getEventCloseStartDate(), assetEventsDto.getEventCloseEndDate())));
                }

                if(CollectionUtils.isNotEmpty(assetEventsDto.getStatuses())) {
                    predicates.add(criteriaBuilder.and(root.get("status").in(assetEventsDto.getStatuses())));
                } else {
                    // Avoiding InActive status
                    predicates.add(criteriaBuilder.and(criteriaBuilder.notEqual(root.get("status"), StatusList.InActive.name())));
                }

                if(Objects.nonNull(assetUuids)) {
                    predicates.add(criteriaBuilder.and(root.get("assetUuid").in(assetUuids)));
                }

                // Search on deleted
                predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));

                return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
            }
        }, pageable);
        eventsPage.getTotalElements();        // get total elements
        eventsPage.getTotalPages();           // get total pages
        eventsPage.getContent();       // get List of events
        return eventsPage;
    }

    private Set<UUID> getAssetsForModification(AssetEventsDto assetEventsDto) {
        List<Event> events = eventRepository.findAll((Specification<Event>) (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Modification
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get("referenceId"), eventSupport.getUuidFromString(assetEventsDto.getReferenceId()))));

            // Search on createdDate (eventDate)
            if (isNotEmpty(assetEventsDto.getEventStartDate()) &&
                    isNotEmpty(assetEventsDto.getEventEndDate())) {
                predicates.add(criteriaBuilder.and(criteriaBuilder.between(root.get("createdDate"),
                        assetEventsDto.getEventStartDate(), assetEventsDto.getEventEndDate())));
            }

            // Search on eventCloseDate (eventCloseDate)
            if (isNotEmpty(assetEventsDto.getEventCloseStartDate()) &&
                    isNotEmpty(assetEventsDto.getEventCloseEndDate())) {
                predicates.add(criteriaBuilder.and(criteriaBuilder.between(root.get("eventCloseDate"),
                        assetEventsDto.getEventCloseStartDate(), assetEventsDto.getEventCloseEndDate())));
            }

            if(CollectionUtils.isNotEmpty(assetEventsDto.getStatuses())) {
                predicates.add(criteriaBuilder.and(root.get("status").in(assetEventsDto.getStatuses())));
            } else {
                // Avoiding InActive status
                predicates.add(criteriaBuilder.and(criteriaBuilder.notEqual(root.get("status"), StatusList.InActive.name())));
            }

            // Search on deleted
            predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));

            return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
        });

        return events.stream().map(Event::getAssetUuid).collect(Collectors.toSet());
    }

    public Set<UUID> getAssetUuidsByModification(String modificationUid) {
        List<Event> modificationEvents = eventRepository.findByReferenceIdAndDeleted(eventSupport.getUuidFromString(
                modificationUid), false);
        return modificationEvents.stream().map(Event::getAssetUuid).collect(Collectors.toSet());
    }

    /**
     * Get Units Shopped
     *
     * @param assetUuid AssetUUID
     * @return List of EventDto
     */
    public List<EventDto> getUnitsShopped(String assetUuid) {
        // Fetch events with asset_uuid and status SHOPPED/OPEN
        List<Event> events = fetchShoppedOrOpenEventsByAsset(assetUuid);

        // Check if there are any SHOPPING type events
        List<Event> filteredEvents = events.stream().filter(event ->
                StringUtils.equals(EVENT_TYPE_CODE_SHOPPING, event.getEventType().getEventTypeCode())).toList();

        if (CollectionUtils.isNotEmpty(filteredEvents)) {
            return filteredEvents.stream().map(event -> eventSupport.mapEventToEventDto(event)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }


    public Set<EventDto> getDsfEventsByCloseOutLocation(UUID closeOutLocationUuid) {

        // Fetch closed DSF events for 12 hours
        Set<Event> closedEvents = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatusAndEventDateBetween(
                closeOutLocationUuid, WORK_ITEM_TYPE_CODE_DSF, StatusList.CLOSED.name(), new Date(
                        new Date().getTime() - TWENTY_FOUR_HOURS_MILLISECONDS/2), new Date());

        // Fetch all open DSF events
        Set<Event> openEvents = eventRepository.findAllByPrimaryEventWorkItemCloseOutLocationAndWorkItemTypeCodeAndStatus(
                closeOutLocationUuid, WORK_ITEM_TYPE_CODE_DSF, StatusList.OPEN.name());
        openEvents.addAll(closedEvents);

        if (CollectionUtils.isNotEmpty(openEvents)) {
            return openEvents.stream().map(event -> eventSupport.mapEventToEventDto(event)).collect(Collectors.toSet());
        }
        return Collections.emptySet();
    }

    /**
     * Get DSF Units within 12 hrs
     *
     * @param assetUuid AssetUUID
     * @return Set of EventDto
     */
    public Set<EventDto> getDSFUnits(String assetUuid) {
        Set<Event> dsfEventsWithAsset = getDSFEventsWithAsset(assetUuid);

        if (CollectionUtils.isNotEmpty(dsfEventsWithAsset)) {
            return dsfEventsWithAsset.stream().map(event -> eventSupport.mapEventToEventDto(event)).collect(Collectors.toSet());
        }
        return Collections.emptySet();
    }

    /**
     * Release unit from ShopLocation
     *
     * @param releaseEventDto ReleaseEventDto
     * @return List of EventDto
     */
    public EventDto releaseUnitFromShopLocation(ReleaseEventDto releaseEventDto) {

        // Fetch event with UUID and Status (SHOPPED)
        Event event = eventRepository.findByUuidAndStatus(eventSupport.getUuidFromString(
                releaseEventDto.getEventUid()), StatusList.SHOPPED.name());
        if (Objects.isNull(event)) {
            throw new ResourceNotFoundException(String.format(NO_OPEN_SHOPPING_EVENT, releaseEventDto.getEventUid()));
        }

        // Fetch eventWorkItem with shoppingEvent and Status (OPEN)
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEventAndStatus(event.getUuid(), StatusList.OPEN.name());
        if (CollectionUtils.isNotEmpty(eventWorkItems)) {
            throw new ResourceNotFoundException(String.format(ALL_WORK_ITEMS_SHOULD_BE_CLOSED_DEFERRED, releaseEventDto.getEventUid()));
        }

        //Close the shopping event workitem
        EventWorkItem shoppingEventWorkItem = eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId());
        shoppingEventWorkItem.setCloseoutDescription(releaseEventDto.getReleaseDescription());
        shoppingEventWorkItem.setCloseoutDate(releaseEventDto.getReleaseDateTime());
        shoppingEventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(releaseEventDto.getReleasedLocationUuid()));
        shoppingEventWorkItem.setStatus(StatusList.CLOSED.name());
        shoppingEventWorkItem.setLastUpdatedBy(releaseEventDto.getReleasedBy());
        shoppingEventWorkItem.setClosedBy(releaseEventDto.getReleasedBy());
        shoppingEventWorkItem.setLastUpdatedDate(new Date());
        eventWorkItemRepository.save(shoppingEventWorkItem);

        // Fetch eventWorkItem with event and Status (CLOSED)
        List<EventWorkItem> eventWorkItemsClosed = eventWorkItemRepository.findByShoppingEventAndStatusIgnoreCase(event, StatusList.CLOSED.name());
        /*List<UUID> modificationReferenceUuidList = new ArrayList<>();
        eventWorkItemsClosed.forEach(eventWorkItem -> {
            if(StringUtils.equalsIgnoreCase(eventWorkItem.getWorkItemType().getWorkItemCode(), WORK_ITEM_CODE_MD) &&
                    Objects.nonNull(eventWorkItem.getReferenceId())) {
                modificationReferenceUuidList.add(eventWorkItem.getReferenceId());
            }
        });

        List<Modification> modificationList = modificationRepository.findAllByUuidInAndStatus(
                modificationReferenceUuidList, StatusList.Active.name());
        Map<UUID, Modification> modificationMap = modificationList.stream().collect(Collectors.toMap(
                Modification::getUuid, Function.identity()));*/

        if (CollectionUtils.isNotEmpty(eventWorkItemsClosed)) {
            // Update event
            event.setEventCloseDate(releaseEventDto.getReleaseDateTime());
            event.setStatus(StatusList.CLOSED.name());
            event.setLastUpdatedDate(new Date());
            event.setLastUpdatedBy(releaseEventDto.getReleasedBy());
            eventRepository.save(event);

            // Fetch eventWorkItem with event and Status (CLOSED)
            Map<UUID, List<EventWorkItem>> eventWorkItemsClosedMap = eventWorkItemRepository.findAllByEvent_UuidInAndStatusIsNot(
                    eventWorkItemsClosed.stream().map(eventWorkItem -> {
                                eventWorkItem.setDuplicateEventWorkItemId(null);
                                return eventWorkItem.getEvent().getUuid();
                            }
                    ).collect(Collectors.toList()), StatusList.CLOSED.name()).stream().collect(groupingBy(
                    eventWorkItem -> eventWorkItem.getEvent().getUuid()));

            LinkedHashMap<Integer, EventRelease> eventReleaseMap = new LinkedHashMap<>();
            // Closing related events
            eventWorkItemsClosed.forEach(eventWorkItem -> {
                filterEventToClose(eventWorkItem, releaseEventDto, eventWorkItemsClosedMap, eventReleaseMap);
            });

            cloneWorkItemsSaveLogic(eventReleaseMap);
        }

        // Fetch eventWorkItem with event and Status (DEFERRED)
        List<EventWorkItem> eventWorkItemsDeferred = eventWorkItemRepository.findByShoppingEventAndStatusIgnoreCase(event, StatusList.DEFERRED.name());
        if (CollectionUtils.isNotEmpty(eventWorkItemsDeferred)) {
            // call master data to fetch codes
            List<UUID> incidentCreateMetaTagCodeUuids = eventsSupport.getMetaTagCodeUuidsByGroupName(INCIDENT_CREATE);
            List<UUID> deferredWorkItemUuids = new ArrayList<>();
            List<Long> deferredWorkItemIds = new ArrayList<>();
            eventWorkItemsDeferred.forEach(eventWorkItem -> {
                deferredWorkItemUuids.add(eventWorkItem.getUuid());
                deferredWorkItemIds.add(eventWorkItem.getEventWorkItemId());
            });

            Map<UUID, List<EventComments>> eventCommentsMap = eventCommentsRepository.findByEventWorkItem_UuidIn(deferredWorkItemUuids)
                    .stream().collect(groupingBy(eventComment -> eventComment.getEventWorkItem().getUuid()));

            List<EventWorkItemMetaTags> filteredEventWorkItemMetaTags = new ArrayList<>();
            Set<EventWorkItemMetaTags> deferredWorkItemMetaTags = eventWorkItemMetaTagsRepository
                    .findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(deferredWorkItemIds, StatusList.Active.name(), false);
            deferredWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {
                if(incidentCreateMetaTagCodeUuids.contains(eventWorkItemMetaTag.getMetaTagCodeUuid())) {
                    filteredEventWorkItemMetaTags.add(eventWorkItemMetaTag);
                }
            });
            Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap = filteredEventWorkItemMetaTags.stream().collect(groupingBy(
                    eventWorkItemMetaTag -> eventWorkItemMetaTag.getEventWorkItem().getUuid()));

            eventWorkItemsDeferred.forEach(eventWorkItem -> {

                // Clone work item and update event
                EventWorkItem savedEventWorkItem = cloneWorkItem(releaseEventDto, eventWorkItem);

                // Clone Event comments of the deferred workItem and the new workItem
                eventCommentsService.cloneEventCommentsForDeferred(eventWorkItem, savedEventWorkItem, eventCommentsMap);

                // Clone incident_create event work item meta tags of the deferred workItem to the new workItem
                eventWorkItemMetaTagsService.cloneEventWorkItemMetaTags(eventWorkItem, savedEventWorkItem, releaseEventDto.getReleasedBy(), eventWorkItemMetaTagsMap);
            });
        }

        // Fetch eventWorkItem with event and Status (ACTIVE)
        List<EventWorkItem> eventWorkItemsActive = eventWorkItemRepository.findByShoppingEventAndStatusIgnoreCase(event, StatusList.Active.name());
        if (CollectionUtils.isNotEmpty(eventWorkItemsActive)) {

            // Fetch eventWorkItem with event and Status (CLOSED)
            Map<UUID, List<EventWorkItem>> eventWorkItemsClosedMap = eventWorkItemRepository.findAllByEvent_UuidInAndStatusIsNot(
                    eventWorkItemsActive.stream().map(eventWorkItem -> {
                                eventWorkItem.setDuplicateEventWorkItemId(null);
                                return eventWorkItem.getEvent().getUuid();
                            }
                    ).collect(Collectors.toList()), StatusList.CLOSED.name()).stream().collect(groupingBy(
                    eventWorkItem -> eventWorkItem.getEvent().getUuid()));

            LinkedHashMap<Integer, EventRelease> eventReleaseMap = new LinkedHashMap<>();

            eventWorkItemsActive.forEach(eventWorkItem -> {
                eventWorkItem.setCloseoutDescription(releaseEventDto.getReleaseDescription());
                eventWorkItem.setCloseoutDate(releaseEventDto.getReleaseDateTime());
                eventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(releaseEventDto.getReleasedLocationUuid()));
                eventWorkItem.setStatus(StatusList.CLOSED.name());
                eventWorkItem.setLastUpdatedBy(releaseEventDto.getReleasedBy());
                eventWorkItem.setClosedBy(releaseEventDto.getReleasedBy());
                eventWorkItem.setLastUpdatedDate(new Date());
                eventWorkItem.setDuplicateEventWorkItemId(null);

                eventWorkItemRepository.save(eventWorkItem);

                // Closing related events
                filterEventToClose(eventWorkItem, releaseEventDto, eventWorkItemsClosedMap, eventReleaseMap);
            });

            cloneWorkItemsSaveLogic(eventReleaseMap);

            // Update event
            event.setEventCloseDate(releaseEventDto.getReleaseDateTime());
            event.setStatus(StatusList.CLOSED.name());
            event.setLastUpdatedDate(new Date());
            event.setLastUpdatedBy(releaseEventDto.getReleasedBy());
            eventRepository.save(event);
        }

        // Check for DSF event
        closeDSFEvent(eventSupport.getStringFromUuid(event.getAssetUuid()), releaseEventDto.getReleasedBy(),
                releaseEventDto.getReleaseDateTime(), releaseEventDto.getReleaseDescription(), releaseEventDto.getReleasedLocationUuid());

        return eventSupport.mapEventToEventDto(event);
    }

    private void cloneWorkItemsSaveLogic(LinkedHashMap<Integer, EventRelease> eventReleaseMap) {
        List<EventWorkItem> oldWorkItems = new ArrayList<>();
        List<EventWorkItem> newWorkItems = new ArrayList<>();
        eventReleaseMap.values().forEach(eventRelease -> {
            oldWorkItems.add(eventRelease.getOldEventWorkItem());
            newWorkItems.add(eventRelease.getNewEventWorkItem());
        });

        // Save old work items
        eventWorkItemRepository.saveAll(oldWorkItems);

        // Save new work items
        eventWorkItemRepository.saveWorkItems(newWorkItems, eventReleaseMap);

        // Save events
        eventRepository.saveAll(eventReleaseMap.values().stream().map(EventRelease::getEvent).collect(Collectors.toList()));
    }

    public EventDto eventUpdate(final EventDto eventDto, boolean closeOutFlag) {

        // Fetch event
        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(eventDto.getUuid()));
        String initialStatus = event.getStatus();

        if (Objects.nonNull(event)) {
            if (Objects.nonNull(event.getEventWorkItemId())) {
                EventWorkItem existingWorkItem = eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId());


                //Map workItem to existing workItem and update
                eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(existingWorkItem, eventDto.getEventWorkItem());

                EventWorkItemDto eventWorkItemDto = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(existingWorkItem);
                eventDto.setEventWorkItem(eventWorkItemDto);
                // Map eventDto to event
                eventSupport.mapEventDtoToEvent(event, eventDto);

                // Fetch deferred MetaTagCodeIds
                List<String> deferredMetaTagCodesUuids = workItemTypeParametersRepository
                        .findByWorkItemTypeParameterEqualsAndStatusEqualsAndDeleted(DEFERRED_WORK_ITEM_TYPE_PARAMETER,
                                StatusList.Active.name(), false).stream().map(WorkItemTypeParameters::getWorkItemTypeValue)
                                .toList();

                checkIfCreatingAnotherShoppingEvent(event);

                //delete existing event work item meta tags
                metaTagCodeSupport.deleteExistingMetaTagCodes(eventDto.getDeletedMetaTagCodes(), existingWorkItem.getUuid(), eventDto.getLastUpdatedBy());

                //create event work item meta tags
                if (CollectionUtils.isNotEmpty(eventDto.getEventWorkItemMetaTags())) {
                    eventDto.getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> eventWorkItemMetaTagsDto
                            .setEventWorkItem(eventWorkItemDto));
                    eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(eventDto.getEventWorkItemMetaTags());
                }
                //create event Comments
                if (Objects.nonNull(eventDto.getEventComments())) {
                    eventDto.getEventComments().setEventWorkItem(eventWorkItemDto);
                    if (Objects.nonNull(eventDto.getEventComments().getCommentText())) {
                        eventCommentsService.createEventComments(eventDto.getEventComments(), false);
                    }
                }

                updateStatusAndCheckIfItNeedsToBeCloned(existingWorkItem, event, deferredMetaTagCodesUuids, closeOutFlag);

                // Checking for the shopping events and with status not closed
                if(!StringUtils.equalsIgnoreCase(initialStatus, StatusList.CLOSED.name()) && StringUtils
                        .equalsIgnoreCase(event.getEventType().getEventTypeCode(), EVENT_TYPE_CODE_SHOPPING)) {
                    event.setStatus(StatusList.SHOPPED.name());
                }

                existingWorkItem = eventWorkItemRepository.save(existingWorkItem);
                Event updatedEvent = eventRepository.save(event);
                EventDto updatedEventDto = eventSupport.mapEventToEventDto(updatedEvent);

                // Mail sending
                alertUtils.sendAlert(updatedEventDto, NotificationTriggerType.CREATE_AND_UPDATE.getKey());

                return updatedEventDto;
            } else {
                throw new ResourceNotFoundException(EVENT_WORK_ITEM_MANDATORY);
            }
        } else {
            throw new ResourceNotFoundException(String.format(EVENT_NOT_AVAILABLE, eventSupport.getUuidFromString(
                    eventDto.getUuid())));
        }
    }

    private void updateStatusAndCheckIfItNeedsToBeCloned(EventWorkItem workItem, Event event, List<String>
            deferredMetaTagCodesUuids, boolean closeOutFlag) {

        List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsAndDeleted(workItem.getEventWorkItemId(),
                        StatusList.Active.name(), false);

        List<String> metaTagCodes = eventWorkItemMetaTags.stream().map(ewmt -> eventSupport
                .getStringFromUuid(ewmt.getMetaTagCodeUuid())).toList();

        boolean deferredFlag = false;
        boolean alreadyDeferred = false;
        if(metaTagCodes.stream().anyMatch(deferredMetaTagCodesUuids::contains)) {
            if (!StringUtils.equalsIgnoreCase(
                    workItem.getStatus(), StatusList.DEFERRED.name())) { // Second check is to not update the close out date in updating a deferred work item
                alreadyDeferred = true;
            } else {
                deferredFlag = true;
            }
        }

        if(alreadyDeferred) {
            if(closeOutFlag) {
                closeWorkItem(workItem, event.getLastUpdatedBy(), event);
                cloneWorkItemWithCreateMetaTagCodes(workItem, event, eventWorkItemMetaTags);
            } else {
                workItem.setStatus(StatusList.DEFERRED.name());
                workItem.setLastUpdatedBy(event.getLastUpdatedBy());
            }
        } else if(deferredFlag) {
            if(closeOutFlag) {
                closeWorkItem(workItem, event.getLastUpdatedBy(), event);
                cloneWorkItemWithCreateMetaTagCodes(workItem, event, eventWorkItemMetaTags);
            } else {
                workItem.setStatus(StatusList.DEFERRED.name());
                workItem.setLastUpdatedBy(event.getLastUpdatedBy());
                workItem.setLastUpdatedDate(new Date());
            }
        } else if(closeOutFlag) {
            closeWorkItem(workItem, event.getLastUpdatedBy(), event);

            event.setStatus(StatusList.CLOSED.name());
            event.setEventCloseDate(workItem.getCloseoutDate());
        } else {
            workItem.setStatus(StatusList.OPEN.name());
            workItem.setLastUpdatedBy(event.getLastUpdatedBy());
            workItem.setLastUpdatedDate(new Date());

            event.setStatus(StatusList.OPEN.name());
            event.setEventCloseDate(null);
        }
    }

    private void closeWorkItem(EventWorkItem workItem, String lastUpdatedBy, Event event) {
        if (ObjectUtils.isNotEmpty(event.getEventCloseDate()) &&
                ObjectUtils.isNotEmpty(workItem.getCloseoutDate()) &&
                !DateUtils.isSameInstant(workItem.getCloseoutDate(), event.getEventCloseDate())) {
            workItem.setCloseoutDate(event.getEventCloseDate());
        } else if (ObjectUtils.isEmpty(workItem.getCloseoutDate())) {
            workItem.setCloseoutDate(new Date());
        }
        workItem.setStatus(StatusList.CLOSED.name());
        workItem.setLastUpdatedBy(lastUpdatedBy);
        workItem.setClosedBy(lastUpdatedBy);
        workItem.setLastUpdatedDate(new Date());
    }

    private void cloneWorkItemWithCreateMetaTagCodes(EventWorkItem eventWorkItem, Event event,
                                                     List<EventWorkItemMetaTags> eventWorkItemMetaTags) {

        EventWorkItem newEventWorkItem = eventWorkItemRepository.save(createEventWorkItem(eventWorkItem));

        // Meta tags clone for only incident create codes
        List<EventWorkItemMetaTags> filteredEventWorkItemMetaTags = new ArrayList<>();
        List<EventWorkItemMetaTags> newEventWorkItemMetaTags = new ArrayList<>();

        List<UUID> incidentCreateMetaTagCodeUuids = eventsSupport.getMetaTagCodeUuidsByGroupName(INCIDENT_CREATE);
        eventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {
                    if (incidentCreateMetaTagCodeUuids.contains(eventWorkItemMetaTag.getMetaTagCodeUuid())) {
                        filteredEventWorkItemMetaTags.add(eventWorkItemMetaTag);
                    }
                });
        if(CollectionUtils.isNotEmpty(filteredEventWorkItemMetaTags)) {
            filteredEventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {
                // New event work item meta tag
                newEventWorkItemMetaTags.add(metaTagCodeSupport.mapEventWorkItemMetaTagForDeferred(
                        eventWorkItemMetaTag, newEventWorkItem, event.getLastUpdatedBy()));
            });

            eventWorkItemMetaTagsRepository.saveAll(newEventWorkItemMetaTags);
        }
        event.setEventWorkItemId(newEventWorkItem.getEventWorkItemId());
        event.setStatus(StatusList.OPEN.name());
        event.setEventCloseDate(null);
    }

    /**
     * Create WorkItem for Shop Unit
     *
     * @param assetUid         Asset UID
     * @param shoppingEventUid Event UID
     * @param workItemTypeUid  WorkItemType UID
     * @param eventDto         Event Dto
     * @return List of EventWorkItemDto
     */
    public List<EventWorkItemDto> createWorkItemForShopUnit(String assetUid, String shoppingEventUid, String workItemTypeUid, EventDto eventDto) {

        List<EventWorkItemDto> eventWorkItemDtoList = new ArrayList<>();

        // Fetch WorkItemType
        WorkItemType workItemType = workItemTypeRepository.findByUuid(eventSupport.getUuidFromString(workItemTypeUid));

        if (Objects.isNull(workItemType)) {
            throw new ResourceNotFoundException(String.format(WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_UID, workItemTypeUid));
        }

        // WorkItemTypeParameters
        WorkItemTypeParameters workItemTypeParameter = workItemTypeParametersRepository
                .findByWorkItemTypeAndWorkItemTypeParameterAndStatusEquals(workItemType, WORK_ITEM_TYPE_PARAMETER_SHOPPING_TASK_UID, StatusList.Active.name());

        // Fetch shopping event by eventUId, assetUId
        Event shoppingEvent = eventRepository.findByUuidAndAssetUuid(eventSupport.getUuidFromString(shoppingEventUid), eventSupport
                .getUuidFromString(assetUid));
        if (Objects.isNull(shoppingEvent)) {
            throw new ResourceNotFoundException(String.format(EVENT_BY_EVENT_UID_ASSET_UID_IS_NOT_AVAILABLE, shoppingEventUid, assetUid));
        }

        // Check if WorkItemCode is SFD or HL
        if (StringUtils.equals(workItemType.getCreateDuringShopping(), CreateDuringShopping.AddEventWI.name())
                && Objects.nonNull(workItemTypeParameter) && StringUtils.isNotBlank(workItemTypeParameter.getWorkItemTypeValue())) {

            // Fetch EventType by WorkItemType
            EventType eventType = eventTypeRepository.findByUuid(eventSupport.getUuidFromString(workItemTypeParameter.getWorkItemTypeValue()));

            eventDto.setEventType(eventTypeSupport.mapEventTypeToEventTypeDto(eventType));
            eventDto.getEventWorkItem().setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemType));
            eventDto.getEventWorkItem().setShoppingEvent(eventSupport.mapEventToEventDto(shoppingEvent));
            EventDto newEventDto = createEvent(eventDto);

            // Add EventWorkItem to EventWorkItemDtoList
            eventWorkItemDtoList.add(newEventDto.getEventWorkItem());

            /*// Link new EventWorkItem to current shopping event
            shoppingEvent.setEventWorkItemId(newEventDto.getEventWorkItemUid());
            eventRepository.save(shoppingEvent);*/
        } // Check if create during shopping is AddWI
        else if (StringUtils.equals(workItemType.getCreateDuringShopping(), CreateDuringShopping.AddWI.name())
            /*&& Objects.nonNull(workItemTypeParameter) && StringUtils.isBlank(workItemTypeParameter.getWorkItemTypeValue())*/) {

            eventDto.getEventWorkItem().setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemType));
            eventDto.getEventWorkItem().setShoppingEvent(eventSupport.mapEventToEventDto(shoppingEvent));
            eventDto.getEventWorkItem().setEvent(eventSupport.mapEventToEventDto(shoppingEvent));

            // Create new EventWorkItem
            EventWorkItem newEventWorkItem = eventWorkItemRepository.save(eventWorkItemSupport
                    .mapEventWorkItemDtoToEventWorkItem(eventDto.getEventWorkItem()));
            EventWorkItemDto eventWorkItemDto = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(newEventWorkItem);
            // Add EventWorkItem to EventWorkItemDtoList
            eventWorkItemDtoList.add(eventWorkItemDto);

            /*// Link new EventWorkItem to current shopping event
            shoppingEvent.setEventWorkItemId(newEventWorkItem.getEventWorkItemId());
            eventRepository.save(shoppingEvent);*/

            //create event work item meta tags
            if (CollectionUtils.isNotEmpty(eventDto.getEventWorkItemMetaTags())) {
                eventDto.getEventWorkItemMetaTags().forEach(eventWorkItemMetaTagsDto -> eventWorkItemMetaTagsDto
                        .setEventWorkItem(eventWorkItemDto));
                eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(eventDto.getEventWorkItemMetaTags());
            }
        }

        return eventWorkItemDtoList;
    }

    /**
     * Get event for Shop Unit
     *
     * @param assetUid        assetUid
     * @param unitId          unitId
     * @param workItemTypeUid workItemTypeUid
     * @return List of EventDto
     */
    public List<EventDto> getEventForShopUnit(String assetUid, String unitId, String workItemTypeUid) {

        List<EventDto> listEventDto = new ArrayList<>();

        // Fetch WorkItemType
        WorkItemType workItemType = workItemTypeRepository.findByUuid(eventSupport.getUuidFromString(workItemTypeUid));

        // Fetch EventType
        EventType eventType = eventTypeRepository.findFirstByWorkItemTypeEquals(workItemType);

        if (Objects.isNull(workItemType)) {
            throw new ResourceNotFoundException(String.format(WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_UID, workItemTypeUid));
        }

        // Check if WorkItemCode is MD
        if (StringUtils.equalsAny(workItemType.getWorkItemCode(), WORK_ITEM_CODES_MODS)) {

            List<Event> eventsList = eventRepository.findByAssetUuidAndEventTypeAndReferenceIdIsNotNullAndStatus(eventSupport
                    .getUuidFromString(assetUid), eventType, StatusList.OPEN.name());

            if(StringUtils.equalsIgnoreCase(eventType.getWorkItemType().getWorkItemCode(), PARTS_CHANGE_OUT_WORK_ITEM_CODE)) {
                eventsList.addAll(eventRepository.findByAssetUuidAndEventTypeAndReferenceIdIsNotNullAndStatus(eventSupport
                        .getUuidFromString(assetUid), eventType, StatusList.CLOSED.name()));
            }
            Event shoppingEvent = eventRepository.findByStatusAndAssetUuidAndEventType_EventTypeCode(
                    StatusList.SHOPPED.name(), eventSupport.getUuidFromString(assetUid), EVENT_TYPE_CODE_SHOPPING);
            // Filtering events which are not already assigned
            List<Event> finalEvents = new ArrayList<>();
            Map<Long, List<Event>> eventMap = eventsList.stream().collect(groupingBy(event -> event.getEventWorkItemId()));
            List<EventWorkItem> primaryEventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(eventMap.keySet());
            primaryEventWorkItems.forEach(primaryEventWorkItem -> {
                if(Objects.isNull(primaryEventWorkItem.getShoppingEvent()) || (StringUtils.equalsIgnoreCase(
                        primaryEventWorkItem.getWorkItemType().getWorkItemCode(),
                        PARTS_CHANGE_OUT_WORK_ITEM_CODE) && (!primaryEventWorkItem.getShoppingEvent().getEventId().equals(
                        shoppingEvent.getEventId()))) ) {
                    finalEvents.addAll(eventMap.get(primaryEventWorkItem.getEventWorkItemId()));
                }
            });

            if (CollectionUtils.isNotEmpty(finalEvents)) {
                Map<UUID, List<Event>> referenceEventsMap = finalEvents.stream().collect(groupingBy(
                        Event::getReferenceId));

                List<UUID> referenceUuids = finalEvents.stream().map(Event::getReferenceId).collect(Collectors.toList());

                List<Modification> modifications = modificationRepository.findAllByUuidInAndStatus(referenceUuids,
                        StatusList.Active.name());

                /* Ignored the metric value check for add task functionality

                List<EventWorkItem> closedEventWorkItems = eventWorkItemRepository
                        .findByReferenceIdInAndStatusIgnoreCase(referenceUuids, StatusList.CLOSED.name());
                Map<UUID, List<EventWorkItem>> referenceClosedWorkItemsMap = closedEventWorkItems.stream().collect(
                        groupingBy(EventWorkItem::getReferenceId));*/
                if (CollectionUtils.isNotEmpty(modifications)) {
                    modifications.forEach(modification -> {
                        /* Ignored the metric value check for add task functionality

                        if(Objects.nonNull(modification.getModificationMetricValue())) {
                            // get last closed work item and if none are there check if the metric value is lesser than the current date-mod created date difference
                            // Check if there are any closed work items
                            Date currentDate = new Date();
                            if(referenceClosedWorkItemsMap.containsKey(modification.getUuid())) {
                                List<EventWorkItem> closedEventWorkItemList = referenceClosedWorkItemsMap.get(
                                        modification.getUuid());
                                Date closeoutDate = closedEventWorkItemList.stream().max(Comparator.comparing(
                                        EventWorkItem::getCloseoutDate)).get().getCloseoutDate();
                                int days = eventSupport.daysBetween(closeoutDate, currentDate);
                                if(modification.getModificationMetricValue()<=days) {
                                    referenceEventsMap.get(modification.getUuid()).forEach(event ->
                                            listEventDto.add(eventSupport.mapEventToEventDto(event)));
                                }
                            } else {
                                int days = eventSupport.daysBetween(modification.getCreatedDate(), currentDate);
                                if(modification.getModificationMetricValue()<=days) {
                                    referenceEventsMap.get(modification.getUuid()).forEach(event ->
                                            listEventDto.add(eventSupport.mapEventToEventDto(event)));
                                }
                            }
                        } else*/
                        referenceEventsMap.get(modification.getUuid()).forEach(event -> listEventDto.add(eventSupport.mapEventToEventDto(event)));
                    });
                } else {
                    throw new ResourceNotFoundException(NO_ACTIVE_MODIFICATIONS);
                }
            } else {
                throw new ResourceNotFoundException(String.format(NO_EVENTS_FOUND_FOR_UNIT_ID_WORK_ITEM_TYPE, unitId, eventType.getWorkItemType().getWorkItemDescription()));
            }
        } else {
            // Fetch open events by AssetUId
            List<Event> events = eventRepository.findByAssetUuidAndEventTypeAndStatus(eventSupport.getUuidFromString(
                    assetUid), eventType, StatusList.OPEN.name());

            // Filtering events which are not already assigned
            List<Event> finalEvents = new ArrayList<>();
            Map<Long, List<Event>> eventMap = events.stream().collect(groupingBy(event -> event.getEventWorkItemId()));
            List<EventWorkItem> primaryEventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(eventMap.keySet());
            primaryEventWorkItems.forEach(primaryEventWorkItem -> {
                if(Objects.isNull(primaryEventWorkItem.getShoppingEvent())) {
                    finalEvents.addAll(eventMap.get(primaryEventWorkItem.getEventWorkItemId()));
                }
            });

            if (CollectionUtils.isNotEmpty(finalEvents)) {
                List<EventDto> eventDtoList = finalEvents.stream().map(event -> eventSupport.mapEventToEventDto(event)).toList();
                listEventDto.addAll(eventDtoList);
            } else {
                throw new ResourceNotFoundException(String.format(NO_EVENTS_FOUND_FOR_UNIT_ID, unitId));
            }
        }
        return listEventDto;
    }

    /**
     * Update WorkItemForShopUnit
     *
     * @param eventDtoList eventDtoList
     * @return List of EventWorkItemDto
     */
    public List<EventWorkItemDto> updateWorkItemForShopUnit(List<EventDto> eventDtoList, UUID shoppingEventUuid, UUID workItemTypeUid) {

        List<EventWorkItemDto> eventWorkItemDtoList = new ArrayList<>();

        // Shopping Event
        Event shoppingEvent = eventRepository.findByUuid(shoppingEventUuid);

        // Fetch WorkItemType
        WorkItemType workItemType = workItemTypeRepository.findByUuid(workItemTypeUid);

        if (CollectionUtils.isNotEmpty(eventDtoList)) {
            eventDtoList.forEach(eventForWI -> {

                // Fetch Event
                Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(eventForWI.getUuid()));

                // Fetch EventWorkItem by Event
                List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByEventAndStatusIgnoreCase(event, StatusList.OPEN.name());
                if(StringUtils.equalsIgnoreCase(event.getEventType().getWorkItemType().getWorkItemCode(),
                        PARTS_CHANGE_OUT_WORK_ITEM_CODE) && CollectionUtils.isEmpty(eventWorkItems)) {
                    EventWorkItem newCloneWorkItem = cloneWorkItemV3(eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId()));
                    eventWorkItems.add(newCloneWorkItem);
                }

                if (CollectionUtils.isNotEmpty(eventWorkItems)) {
                    eventWorkItems.forEach(eventWorkItem -> {

                        // Set Shopping WorkItem
                        eventWorkItem.setWorkItemType(workItemType);
                        eventWorkItem.setShoppingEvent(shoppingEvent);

                        // Save WorkItem
                        EventWorkItem updatedWorkItem = eventWorkItemRepository.save(eventWorkItem);

                        // Add EventWorkItem to EventWorkItemDtoList
                        eventWorkItemDtoList.add(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(updatedWorkItem));
                    });
                }
            });
        }

        return eventWorkItemDtoList;
    }

    public AlertsMappings prepareAlertsMapping(String eventUuid) {

        Set<UUID> assetUuids = new HashSet<>();
        AlertsMappings alertsMappings = new AlertsMappings();

        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(eventUuid));
        EventDto eventDto = eventSupport.mapEventToEventDto(event);
        List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsList = eventWorkItemMetaTagsService
                .getEventWorkItemMetaTagsByEventWorkItem(eventDto.getEventWorkItemUid());
        List<EventComments> eventComments = eventCommentsRepository
                .findByEventWorkItem(eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId()));

        assetUuids.add(eventSupport.getUuidFromString(eventDto.getAssetUuid()));
        eventDto.setEventWorkItemMetaTags(eventWorkItemMetaTagsList);

        LinkedHashSet<EventUnitIdDto> eventAndUnitInformation = eventsSupport.getEventAndUnitInformation(List.of(eventDto), assetUuids, new HashMap<>());

        if (CollectionUtils.isNotEmpty(eventAndUnitInformation)) {
            Optional<EventUnitIdDto> optionalEventUnitIdDto = eventAndUnitInformation.stream().findFirst();

            if (optionalEventUnitIdDto.isPresent()) {
                EventUnitIdDto eventUnitIdDto = optionalEventUnitIdDto.get();
                List<MetaTagCodeDto> metaTagCodes = eventUnitIdDto.getEvent().getEventWorkItemMetaTags().stream().map(
                        eventWorkItemMetaTagsDto -> eventsSupport.getMetaTagCodeByUuid(eventWorkItemMetaTagsDto
                                .getMetaTagCodeUuid())).toList();

                if (CollectionUtils.isNotEmpty(metaTagCodes)) {
                    Optional<MetaTagCodeDto> optionalMetaTagCodeDto = metaTagCodes.stream().filter(metaTagCodeDto -> StringUtils.equalsIgnoreCase(
                            metaTagCodeDto.getMetaTag().getMetaName(), FAILURE_CODES)).findFirst();
                    if (optionalMetaTagCodeDto.isPresent()) {
                        MetaTagCodeDto failureCode = optionalMetaTagCodeDto.get();
                        MetaTagCodeDto parentCode = eventsSupport.getMetaTagCodeById(failureCode.getParentUuid());

                        alertsMappings.setFinalMetaTagCode(failureCode.getDescription());
                        alertsMappings.setMetaTagCodes(metaTagCodes.stream().map(
                                MetaTagCodeDto::getDescription).collect(Collectors.toList()));
                        alertsMappings.setParentMetaTagCode(parentCode.getDescription());
                    }
                }
                if (CollectionUtils.isNotEmpty(eventComments)) {
                    Optional<EventComments> eventCommentsOptional = eventComments.stream().min(Comparator.comparing(EventComments::getEventCommentsId));
                    eventCommentsOptional.ifPresent(comments -> alertsMappings.setEventComments(comments.getCommentText()));
                } else {
                    alertsMappings.setEventComments(null);
                }
                alertsMappings.setEventDate(eventDto.getEventDate().toString());
                alertsMappings.setEventDescription(eventDto.getEventDescription());
                alertsMappings.setEventType(eventDto.getEventType().getEventTypeCode());
                alertsMappings.setEventUuid(eventUuid);
                alertsMappings.setModelCode(eventUnitIdDto.getUnitInfo().getModelCode());
                alertsMappings.setUnitNumber(eventUnitIdDto.getUnitInfo().getUnitId());
            }
        }

        return alertsMappings;
    }

    /**
     * Prepare EventDto using AssetUUID and Modification and eventType
     *
     * @param assetUuid AssetUUID
     * @param modification Modification
     * @param modificationEventType EventType
     * @return EventDto
     */
    private EventDto prepareEventDtoFromModificationAsset(String assetUuid, ModificationDto modification, EventType modificationEventType) {
        EventDto eventDto = new EventDto();
        eventDto.setAssetUuid(assetUuid); // AssetUuid
        eventDto.setReferenceUid(modification.getUuid()); // Modification UUID
        eventDto.setEventDescription(modification.getModificationTitle()); // Modification Title
        eventDto.setEventDate(new Date()); // Current Date
        eventDto.setEventLocation(modification.getModificationNumber()); // Modification Number
        //TODO: Need to add eventLocation, eventCloseDate

        // EventType
        eventDto.setEventType(eventTypeSupport.mapEventTypeToEventTypeDto(modificationEventType));

        /*// EventWorkItem
        //EventWorkItemDto eventWorkItemDto = prepareEventWorkItemForModification(modification, workItemTypeDto);

        // Set EventWorkItem to Event
        eventDto.setEventWorkItem(modificationWorkItem);

        // EventComments
        //EventCommentsDto eventCommentsDto = prepareEventCommentsForModification(modification);

        // Set EventComment to Event
        eventDto.setEventComments(modificationComments);

        //TODO: Map EventWorkItemMetaTags to Event*/

        eventDto.setCreatedBy(modification.getCreatedBy());
        eventDto.setLastUpdatedBy(modification.getCreatedBy());
        return eventDto;
    }

    private static EventCommentsDto prepareEventCommentsForModification(ModificationDto modification) {
        EventCommentsDto eventCommentsDto = new EventCommentsDto();
        eventCommentsDto.setCommentDate(new Date());
        eventCommentsDto.setCommentType(CREATE_EVENT_FROM_MODIFICATION);
        eventCommentsDto.setCommentText(CREATE_EVENT_FROM_MODIFICATION);
        eventCommentsDto.setCreatedBy(modification.getCreatedBy());
        eventCommentsDto.setLastUpdatedBy(modification.getCreatedBy());
        return eventCommentsDto;
    }

    private static EventWorkItemDto prepareEventWorkItemForModification(ModificationDto modification, WorkItemTypeDto workItemTypeDto) {
        EventWorkItemDto eventWorkItemDto = new EventWorkItemDto();
        eventWorkItemDto.setWorkItemDate(new Date()); // Current Date
        eventWorkItemDto.setWorkItemDescription(modification.getModificationTitle()); // Modification Title
        eventWorkItemDto.setReferenceUid(modification.getUuid()); // Modification UUID
        eventWorkItemDto.setWorkItemMetricUuid(modification.getModificationMetricId()); // Modification Metric Id
        eventWorkItemDto.setCreatedBy(modification.getCreatedBy());
        eventWorkItemDto.setLastUpdatedBy(modification.getCreatedBy());

        eventWorkItemDto.setWorkItemType(workItemTypeDto);
        return eventWorkItemDto;
    }

    /**
     * Get OpenWorkItemsToAssociateToShopping
     *
     * @param shoppedDate ShoppedDate
     * @return List of EventWorkItems
     */
    private List<EventWorkItem> getOpenWorkItemsToAssociateToShopping(Date shoppedDate, List<Event> events) {

        if (CollectionUtils.isNotEmpty(events)) {
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByEvent_UuidInAndStatusIgnoreCase(events.stream().map(Event::getUuid).collect(Collectors.toList()), StatusList.OPEN.name());

            // Filter EventWorkItem with WorkItemDate <= Date/Time Shopped and WorkItemType.shoppingTask is TRUE
            List<EventWorkItem> eventWorkItemsByDate = eventWorkItems.stream()
                    .filter(eventWorkItem -> Objects.nonNull(eventWorkItem.getWorkItemDate()) && eventWorkItem
                            .getWorkItemDate().before(shoppedDate)
                            && eventWorkItem.getWorkItemType().getShoppingTask())
                    .toList();

            // Filter EventWorkItem with WorkItemDate) and WorkItemType.shoppingTask is TRUE
            List<EventWorkItem> eventWorkItemsByDateNull = eventWorkItems.stream()
                    .filter(eventWorkItem -> Objects.isNull(eventWorkItem.getWorkItemDate()) &&
                            eventWorkItem.getWorkItemType().getShoppingTask()).toList();

            return Stream.concat(eventWorkItemsByDate.stream(), eventWorkItemsByDateNull.stream()).collect(Collectors.toList());
        }

        return Collections.emptyList();
    }

    /**
     * Create EventWorkItem for Shopping
     *
     * @param unitToShopLocationDto UnitToShopLocationDto
     * @param shoppedEvent          Event
     * @return EventWorkItem
     */
    private EventWorkItem createEventWorkItemForShopping(UnitToShopLocationDto unitToShopLocationDto, Event shoppedEvent
            , String workItemTypeCode, String workItemDescription) {
        // create event work item
        EventWorkItem existingEventWorkItem = eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(unitToShopLocationDto
                .getEventDto().getEventWorkItem());

        // Update shopped details
        existingEventWorkItem.setEvent(shoppedEvent);
        existingEventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(unitToShopLocationDto.getShopLocationUuid()));
        existingEventWorkItem.setWorkItemDate(unitToShopLocationDto.getShoppedDateTime());
        existingEventWorkItem.setWorkItemDescription(workItemDescription);
        existingEventWorkItem.setShoppingEvent(shoppedEvent);

        // WorkItemType
        existingEventWorkItem.setWorkItemType(workItemTypeSupport.validateAndGetWorkItemTypeByCode(workItemTypeCode));

        return existingEventWorkItem;
    }

    /**
     * Create SCHEDULED/UNSCHEDULED Event and WorkItem
     *
     * @param unitToShopLocationDto UnitToShopLocationDto
     * @param event                 Event
     * @param workItemTypeCode      WorkItemTypeCode
     * @return Event
     */
    private Event createScheduleOrUnScheduledEventAndWorkItem(UnitToShopLocationDto unitToShopLocationDto, Event event,
                                                              String workItemTypeCode, String workItemDescription, Event shoppingEvent) {

        // Create EventWorkItem
        EventWorkItem eventWorkItem = eventWorkItemRepository.save(createEventWorkItemForShopping(
                unitToShopLocationDto, shoppingEvent
                , workItemTypeCode, workItemDescription));

        // Create Event
        event.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
        Event savedEvent = eventRepository.save(event);

        eventWorkItem.setEvent(savedEvent);
        eventWorkItemRepository.save(eventWorkItem);

        return savedEvent;
    }

    /**
     * Get ShoppingType by EventType
     *
     * @param eventType EventType
     * @return ShoppingType
     */
    private ShoppingType getShoppingTypeByEventType(EventType eventType) {
        ShoppingType shoppingType = shoppingTypeRepository.findByEventType(eventType);
        if (Objects.nonNull(shoppingType)) {
            return shoppingType;
        }
        return null;
    }

    /**
     * Get StandardTasks
     *
     * @param shoppingType ShoppingType
     * @param assetUuid    AssetUUID
     * @return List of ShoppingTypeWorkItem
     */
    private List<ShoppingTypeWorkItem> getStandardTasks(ShoppingType shoppingType, String assetUuid) {
        List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository
                .findByShoppingTypeAndReferenceIdIsNullAndWorkItemType_WorkItemCodeIn(shoppingType, WORK_ITEM_CODES_STANDARD_TASKS);
        if (CollectionUtils.isNotEmpty(shoppingTypeWorkItems)) {
            // Filter by Fleet UUID is NULL
            List<ShoppingTypeWorkItem> filterByFleetUuidNull = shoppingTypeWorkItems.stream()
                    .filter(shoppingTypeWorkItem -> Objects.isNull(shoppingTypeWorkItem.getFleetUuid()))
                    .toList();

            // Filter by Fleet UUID is NOT NULL
            List<ShoppingTypeWorkItem> filterByFleetUuidNotNull = shoppingTypeWorkItems.stream()
                    .filter(shoppingTypeWorkItem -> Objects.nonNull(shoppingTypeWorkItem.getFleetUuid()))
                    .toList();

            // Fetch fleetAssets by assetUuid
            List<FleetAssetDto> fleetAssetsByAssetUuid = eventsSupport.getFleetAssetsByAssetUuid(assetUuid);
            if (CollectionUtils.isNotEmpty(fleetAssetsByAssetUuid)) {
                List<ShoppingTypeWorkItem> filterByAssetUuid = filterByFleetUuidNotNull.stream().filter(shoppingTypeWorkItem ->
                        fleetAssetsByAssetUuid.stream()
                                .anyMatch(fleetAssetDto -> StringUtils.equals(fleetAssetDto.getFleet().getUuid(),
                                        String.valueOf(shoppingTypeWorkItem.getFleetUuid())))
                ).toList();
                return Stream.concat(filterByFleetUuidNull.stream(), filterByAssetUuid.stream()).collect(Collectors.toList());
            }
            return filterByFleetUuidNull;
        }
        return Collections.emptyList();
    }

    /**
     * Add StandardTasks (EventWorkItem)
     *
     * @param unitToShopLocationDto UnitToShopLocationDto
     * @param shoppingTypeWorkItem  ShoppingTypeWorkItem
     * @param shoppedEvent          Event
     */
    private void addStandardTasks(UnitToShopLocationDto unitToShopLocationDto, ShoppingTypeWorkItem shoppingTypeWorkItem, Event shoppedEvent) {
        EventWorkItem eventWorkItem = eventWorkItemSupport.mapEventWorkItemDtoToEventWorkItem(unitToShopLocationDto.getEventDto().getEventWorkItem());
        eventWorkItem.setWorkItemType(shoppingTypeWorkItem.getWorkItemType());

        // Add displayOrder(seconds) to shoppedDateTime
        Date shoppedDate = unitToShopLocationDto.getShoppedDateTime();
        shoppedDate.setSeconds(unitToShopLocationDto.getShoppedDateTime().getSeconds() + shoppingTypeWorkItem.getDisplayOrder());
        eventWorkItem.setWorkItemDate(shoppedDate);

        eventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(unitToShopLocationDto.getShopLocationUuid()));
        eventWorkItem.setWorkItemDescription(shoppingTypeWorkItem.getWorkItemDescription());
        eventWorkItem.setShoppingEvent(shoppedEvent);
        eventWorkItem.setEvent(shoppedEvent);
        eventWorkItem.setReferenceId(shoppingTypeWorkItem.getUuid());
        eventWorkItemRepository.save(eventWorkItem);
    }

    /**
     * Create ShoppingTypeWorkItem
     *
     * @param shoppingTypeList    List of ShoppingType
     * @param eventWorkItemUUID   EventWorkItemUUID
     * @param workItemDescription WorkItemDescription
     */
    private void createShoppingTypeWorkItem(List<ShoppingType> shoppingTypeList, UUID eventWorkItemUUID, String workItemDescription) {
        shoppingTypeList.forEach(shoppingType -> {
            ShoppingTypeWorkItem shoppingTypeWorkItem = new ShoppingTypeWorkItem();
            shoppingTypeWorkItem.setShoppingType(shoppingType);
            shoppingTypeWorkItem.setWorkItemType(workItemTypeSupport.validateAndGetWorkItemTypeByCode(WORK_ITEM_TYPE_CODE_SH));
            shoppingTypeWorkItem.setWorkItemDescription(workItemDescription);
            //TODO: Add FleetUUID
            shoppingTypeWorkItem.setFleetUuid(null);
            shoppingTypeWorkItem.setDisplayOrder(0);
            shoppingTypeWorkItem.setReferenceId(eventWorkItemUUID);
            shoppingTypeWorkItem.setStatus(StatusList.Active.name());
            shoppingTypeWorkItem.setDeleted(false);
            shoppingTypeWorkItem.setCreatedBy(DEFAULT_USER);
            shoppingTypeWorkItem.setLastUpdatedBy(DEFAULT_USER);
            shoppingTypeWorkItemRepository.save(shoppingTypeWorkItem);
        });
    }

    /**
     * Get TurnoverEventComment
     *
     * @param eventWorkItem EventWorkItem
     * @return EventCommentsDto
     */
    private EventCommentsDto getTurnoverEventComment(EventWorkItem eventWorkItem) {
        List<EventComments> eventComments = eventCommentsRepository.findAllByEventWorkItemEqualsOrderByLastUpdatedDate(eventWorkItem);
        if (CollectionUtils.size(eventComments) != 0) {
            return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventComments.get(eventComments.size() - 1));
        }
        return null;
    }

    /**
     * Get ShoppingType
     *
     * @param eventType EventType
     * @return ShoppingType
     */
    private ShoppingTypeDto getShoppingType(EventType eventType) {
        ShoppingType shoppingType = shoppingTypeRepository.findByEventType(eventType);
        if (Objects.nonNull(shoppingType)) {
            return shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType);
        }
        return null;
    }


    /**
     * Create EventWorkItem
     *
     * @param existingEventWorkItem EventWorkItem
     * @return EventWorkItem
     */
    private EventWorkItem createEventWorkItem(EventWorkItem existingEventWorkItem) {
        EventWorkItem eventWorkItem = new EventWorkItem();
        eventWorkItem.setWorkItemType(existingEventWorkItem.getWorkItemType());
        eventWorkItem.setEvent(existingEventWorkItem.getEvent());
        eventWorkItem.setShoppingEvent(existingEventWorkItem.getShoppingEvent());
//        eventWorkItem.setDuplicateEventWorkItemId(existingEventWorkItem.getDuplicateEventWorkItemId());
        eventWorkItem.setWorkItemDescription(existingEventWorkItem.getWorkItemDescription());
        eventWorkItem.setWorkItemMetricUuid(existingEventWorkItem.getWorkItemMetricUuid());
        eventWorkItem.setWorkItemDate(existingEventWorkItem.getWorkItemDate());
        /* Removing this as it is creating new work items with close out date populated and open status

        eventWorkItem.setCloseoutDescription(existingEventWorkItem.getCloseoutDescription());
        eventWorkItem.setCloseoutLocationUuid(existingEventWorkItem.getCloseoutLocationUuid());
        eventWorkItem.setCloseoutLocationOther(existingEventWorkItem.getCloseoutLocationOther());
        eventWorkItem.setCloseoutDate(existingEventWorkItem.getCloseoutDate());*/
        eventWorkItem.setReferenceId(existingEventWorkItem.getReferenceId());
        eventWorkItem.setStatus(StatusList.OPEN.name());
        eventWorkItem.setDeleted(Boolean.FALSE);
        eventWorkItem.setCreatedBy(existingEventWorkItem.getCreatedBy());
        eventWorkItem.setLastUpdatedBy(existingEventWorkItem.getLastUpdatedBy());
        return eventWorkItem;
    }

    private Event checkIfCreatingAnotherShoppingEvent(Event initialEvent) {
        try {
            Event shoppingEvent = eventRepository.findByStatusAndAssetUuidAndEventType_EventTypeCode(
                    StatusList.SHOPPED.name(), initialEvent.getAssetUuid(), EVENT_TYPE_CODE_SHOPPING);
            if (Objects.nonNull(shoppingEvent)) {
                if (eventsUtils.isNullOrZero(initialEvent.getEventId()) || (!eventsUtils.isNullOrZero(initialEvent.getEventId()) &&
                        !initialEvent.getEventId().equals(shoppingEvent.getEventId()))) {
                    if (StringUtils.equals(initialEvent.getStatus(), StatusList.SHOPPED.name())
                            && StringUtils.equals(EVENT_TYPE_CODE_SHOPPING, initialEvent.getEventType().getEventTypeCode())) {
                        throw new ExistingShoppingEventException(SHOPPING_EVENT_EXISTS);
                    }
                }
            }
            return shoppingEvent;
        } catch (DataAccessException ex) {
            ex.printStackTrace();
            throw new MultipleShoppingEventException(MULTIPLE_SHOPPING_EVENT_EXISTS);
        }
    }

    private void createScheduledOrUnscheduledEvents(UnitToShopLocationDto unitToShopLocationDto, ShoppingType shoppingType, Event existingEvent, Event shoppedEvent, List<EventDto> responseEventDtoList, List<EventWorkItem> openWorkItemsToAssociateToShopping) {
        if (Objects.nonNull(shoppingType)) {
            // Create new event from existing event
            Event event = createEventFromExistingEvent(existingEvent);
            event.setStatus(StatusList.OPEN.name());

            // Create SCHEDULED or UNSCHEDULED events
            if (shoppingType.getIsPrimary() && !shoppingType.getMaintenance()) { // If the shopping type is primary and not a maintenance(unscheduled)
                if (CollectionUtils.isNotEmpty(openWorkItemsToAssociateToShopping)) {
                    // Check for existing OPEN RF WorkItems
                    boolean isExistingRFWorkItems = openWorkItemsToAssociateToShopping.stream().anyMatch(eventWorkItem ->
                            StringUtils.equals(WORK_ITEM_TYPE_CODE_RF, eventWorkItem.getWorkItemType().getWorkItemCode()));
                    if (!isExistingRFWorkItems) {
                        createUnscheduledEvent(event, unitToShopLocationDto, shoppedEvent, responseEventDtoList);
                    }
                } else {
                    createUnscheduledEvent(event, unitToShopLocationDto, shoppedEvent, responseEventDtoList);
                }
            } else { // If shopping type is secondary
                // Create SCHEDULED Event
                createScheduled(unitToShopLocationDto, shoppingType, shoppedEvent, responseEventDtoList, event);
            }
        }
    }

    private void createScheduled(UnitToShopLocationDto unitToShopLocationDto, ShoppingType shoppingType, Event shoppedEvent, List<EventDto> responseEventDtoList, Event event) {
        EventType scheduledEventType = eventTypeRepository.findByEventTypeCode(EVENT_TYPE_CODE_SCHEDULED);
        event.setEventType(scheduledEventType);
        event.setEventDescription(shoppingType.getShoppingTypeDescription());
        event.setReferenceId(shoppingType.getUuid());
        // Save SCHEDULED event and ST EventWorkItem
        Event scheduledEvent = createScheduleOrUnScheduledEventAndWorkItem(unitToShopLocationDto, event,
                WORK_ITEM_TYPE_CODE_ST, shoppingType.getShoppingTypeDescription(), shoppedEvent);
        // Convert Event to EventDTO and ADD to response
        responseEventDtoList.add(eventSupport.mapEventToEventDto(scheduledEvent));
    }

    private void setStandardTasks(UnitToShopLocationDto unitToShopLocationDto, ShoppingType shoppingType, Event shoppedEvent) {
        // Get Standard Tasks
        List<ShoppingTypeWorkItem> shoppingTypeWorkItems = getStandardTasks(shoppingType
                , unitToShopLocationDto.getEventDto().getAssetUuid());
        if (CollectionUtils.isNotEmpty(shoppingTypeWorkItems)) {
            // Add Standard tasks
            shoppingTypeWorkItems.forEach(shoppingTypeWorkItem -> {
                addStandardTasks(unitToShopLocationDto, shoppingTypeWorkItem, shoppedEvent);
            });
        }
    }

    private Event createEventFromExistingEvent(Event existingEvent) {
        Event event = new Event();
        event.setEventDate(existingEvent.getEventDate());
        event.setEventType(existingEvent.getEventType());
        event.setEventCloseDate(existingEvent.getEventCloseDate());
        event.setAssetUuid(existingEvent.getAssetUuid());
        event.setEventDescription(existingEvent.getEventDescription());
        event.setEventLocation(existingEvent.getEventLocation());
        event.setReferenceId(existingEvent.getReferenceId());
        event.setEventWorkItemId(existingEvent.getEventWorkItemId());
        event.setStatus(existingEvent.getStatus());
        event.setDeleted(existingEvent.getDeleted());
        event.setCreatedBy(existingEvent.getCreatedBy());
        event.setLastUpdatedBy(existingEvent.getLastUpdatedBy());
        event.setCreatedDate(existingEvent.getCreatedDate());
        event.setLastUpdatedDate(existingEvent.getLastUpdatedDate());
        event.setSystemClosedDate(existingEvent.getSystemClosedDate());

        return event;
    }

    private List<Event> fetchShoppedOrOpenEventsByAsset(String assetUuid) {
        List<Event> events = eventRepository.findByAssetUuidAndStatusIn(eventSupport.getUuidFromString(assetUuid),
                List.of(StatusList.SHOPPED.name(), StatusList.OPEN.name()));
        return events;
    }

    private void createUnscheduledEvent(Event event, UnitToShopLocationDto unitToShopLocationDto, Event shoppedEvent, List<EventDto> responseEventDtoList) {
        // Make UNSCHEDULED Event
        EventType unscheduledEventType = eventTypeRepository.findByEventTypeCode(EVENT_TYPE_CODE_UNSCHEDULED);
        event.setEventType(unscheduledEventType);
        // Save UNSCHEDULED Event and UNSCHEDULED EventWorkItem
        Event unscheduledEvent = createScheduleOrUnScheduledEventAndWorkItem(
                unitToShopLocationDto, event, WORK_ITEM_TYPE_CODE_UNSC,
                unitToShopLocationDto.getShoppingDescription(), shoppedEvent);
        // Convert Event to EventDTO and ADD to response
        responseEventDtoList.add(eventSupport.mapEventToEventDto(unscheduledEvent));
    }

    private Page<Event> getEventsForAssetLookup(AssetEventsDto assetEventsDto, Pageable pageable, Set<UUID> assetUuids, String[] statuses) {
        Page<Event> eventsPage = eventRepository.findAll(new Specification<Event>() {
            @Override
            public Predicate toPredicate(Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Search on eventTypeCodes
                if (CollectionUtils.isNotEmpty(assetEventsDto.getEventTypeCodes())) {
                    predicates.add(criteriaBuilder.and(root.join("eventType").get("eventTypeCode")
                            .in(assetEventsDto.getEventTypeCodes())));
                }
                // Search on eventDate
                if (isNotEmpty(assetEventsDto.getEventStartDate()) &&
                        isNotEmpty(assetEventsDto.getEventEndDate())) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.between(root.get("eventDate"),
                            assetEventsDto.getEventStartDate(), assetEventsDto.getEventEndDate())));
                }

                if(statuses.length != 0) {
                    predicates.add(criteriaBuilder.and(root.get("status").in(statuses)));
                } else {
                    // Avoiding InActive status
                    predicates.add(criteriaBuilder.and(criteriaBuilder.notEqual(root.get("status"), StatusList.InActive.name())));
                }
                // Search on asset uuids
                predicates.add(criteriaBuilder.and(root.get("assetUuid").in(assetUuids)));

                if(StringUtils.isNotBlank(assetEventsDto.getEventDescriptionSearch())) {
                    predicates.add(criteriaBuilder.and(criteriaBuilder.like(criteriaBuilder.upper(root.get("eventDescription")), "%" +
                            assetEventsDto.getEventDescriptionSearch().toUpperCase() + "%")));
                }

                // Search on deleted
                predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));

                return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
            }
        }, pageable);
        eventsPage.getTotalElements();        // get total elements
        eventsPage.getTotalPages();           // get total pages
        eventsPage.getContent();       // get List of events
        return eventsPage;
    }

    private MorningReportResponseDto buildMorningReportResponse(List<EventUnitIdDto> primaryEventUnits, Date eventDate,
                                                                Map<UUID, List<Event>> roadFailEventsAssetMap,
                                                                Map<String, String> shopLocationNamesMap, List<Event> primaryEvents) {
        MorningReportResponseDto morningReportResponseDto = new MorningReportResponseDto();
        List<ModelEventTypeUnitDto> modelEventTypeUnitList = new ArrayList<>();

        Map<String, List<EventUnitIdDto>> modelCodeGroupMap = primaryEventUnits.stream().collect(
                groupingBy(primaryEventUnit -> primaryEventUnit.getUnitInfo().getModelCode()));

        // fetch events by event type and set them to a map
        Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap = new HashMap<>();
        Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryMap = new HashMap<>();

        generateMapsForDLValue(primaryEventUnits.stream().map(EventUnitIdDto::getEvent).collect(Collectors.toList()),
                eventWorkItemMetaTagsMap, shoppingTypeSummaryMap);

        modelCodeGroupMap.keySet().forEach(key -> {
            ModelEventTypeUnitDto modelEventTypeUnitDto = new ModelEventTypeUnitDto();
            modelEventTypeUnitDto.setModelCode(key);
            modelEventTypeUnitDto.setEventTypeUnitId(buildEventTypeUnitIdDto(modelCodeGroupMap.get(key), eventDate,
                    roadFailEventsAssetMap, shopLocationNamesMap, primaryEvents, eventWorkItemMetaTagsMap, shoppingTypeSummaryMap));
            modelEventTypeUnitList.add(modelEventTypeUnitDto);
        });

        morningReportResponseDto.setModelEventTypeUnitList(modelEventTypeUnitList);

        return morningReportResponseDto;
    }

    private void generateMapsForDLValue(List<EventDto> eventDtoList, Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap,  Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryMap) {
        List<UUID> roadFailEvents = new ArrayList<>();
        List<UUID> shoppingEvents = new ArrayList<>();
        eventDtoList.forEach(eventDto -> {
            String eventTypeCode = eventDto.getEventType().getEventTypeCode();
            if (StringUtils.equals(eventTypeCode, ROAD_FAIL_EVENT_TYPE_CODE)) {
                roadFailEvents.add(eventSupport.getUuidFromString(eventDto.getUuid()));
            } else if(StringUtils.equals(eventTypeCode, EVENT_TYPE_CODE_SHOPPING)) {
                shoppingEvents.add(eventSupport.getUuidFromString(eventDto.getUuid()));
            }
        });

        List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findAllByEventsAndMetaTagCodeAndStatusAndDeleted(roadFailEvents, eventSupport.getUuidFromString(
                        railRoadDefectLevelMetaTagCodeUuid), StatusList.Active.name(), false);
        eventWorkItemMetaTagsMap.putAll(eventWorkItemMetaTags.stream().collect(
                groupingBy(eventWorkItemMetaTag -> eventWorkItemMetaTag.getEventWorkItem().getEvent().getUuid())));

        List<ShoppingTypeSummary> shoppingTypeSummaryList = shoppingTypeWorkItemRepository
                .findPrimaryShoppingTypeByEventUuids(shoppingEvents, true);
        shoppingTypeSummaryMap.putAll(shoppingTypeSummaryList.stream().collect(groupingBy(
                shoppingTypeSummary -> shoppingTypeSummary.getEventUUID())));
    }

    private List<EventTypeUnitIdDto> buildEventTypeUnitIdDto(List<EventUnitIdDto> eventUnits, Date eventDate,
                                                             Map<UUID, List<Event>> roadFailEventsAssetMap,
                                                             Map<String, String> shopLocationNamesMap, List<Event> primaryEvents,
                                                             Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap,
                                                             Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryMap) {
        Map<String, List<EventUnitIdDto>> eventTypeCodeMap = eventUnits.stream().collect(groupingBy(eventUnit ->
                eventUnit.getEvent().getEventType().getEventTypeCode()));
        return eventTypeCodeMap.keySet().stream().map(key -> {
            EventTypeUnitIdDto eventTypeUnitIdDto = new EventTypeUnitIdDto();
            eventTypeUnitIdDto.setEventType(key);
            eventTypeUnitIdDto.setUnitDetails(buildUnitDetailsDto(eventTypeCodeMap.get(key), eventDate, roadFailEventsAssetMap, shopLocationNamesMap, primaryEvents, eventWorkItemMetaTagsMap, shoppingTypeSummaryMap));

            return eventTypeUnitIdDto;
        }).collect(Collectors.toList());
    }

    private List<UnitDetailsDto> buildUnitDetailsDto(List<EventUnitIdDto> eventUnitIdDtoList, Date eventDate,
                                                     Map<UUID, List<Event>> roadFailEventsAssetMap,
                                                     Map<String, String> shopLocationNamesMap,
                                                     List<Event> primaryEvents, Map<UUID,
            List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap,
                                                     Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryMap) {
        Map<String, List<EventUnitIdDto>> unitNumberMap = eventUnitIdDtoList.stream().collect(groupingBy(
                eventUnitIdDto -> eventUnitIdDto.getUnitInfo().getUnitId()));

        return unitNumberMap.keySet().stream().map(key -> {
            // Fetch all the history units with that asset of eventType RF,SH,UNSC,DYN within a span of 30 days from the event date

            UUID assetUuid = eventSupport.getUuidFromString(unitNumberMap.get(key).get(0).getEvent().getAssetUuid());
            Date startDate = new Date(eventDate.getTime() - (TIME_PERIOD_MORNING_REPORT_SHOP * TWENTY_FOUR_HOURS_MILLISECONDS));
            List<Event> events = eventRepository.findAllByAssetUuidAndEventDateBetweenAndEventType_EventTypeCodeInAndStatusIsNotAndDeleted(
                    assetUuid, startDate, eventDate, MORNING_FLEET_EVENT_TYPES, StatusList.InActive.name(), false);
            Set<String> primaryEventUuids = unitNumberMap.get(key).stream().map(eventUnitIdDto -> eventUnitIdDto
                    .getEvent().getUuid()).collect(Collectors.toSet());

            events.addAll(primaryEvents);
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(
                    events.stream().map(Event::getEventWorkItemId).collect(Collectors.toSet()));
            Map<String, EventWorkItem> eventWorkItemMap = new HashMap<>();
            eventWorkItems.forEach(eventWorkItem -> eventWorkItemMap.put(eventSupport.getStringFromUuid(
                    eventWorkItem.getEvent().getUuid()), eventWorkItem));
            events.removeAll(primaryEvents);
            events.removeIf(event -> primaryEventUuids.contains(event.getUuid()));

            List<EventDto> historyEvents = events.stream().map(event -> eventSupport.mapEventToEventDto(event)).collect(Collectors.toList());


            UnitDetailsDto unitDetailsDto = new UnitDetailsDto();

            //In this unitNumberMap.get(key) get events and no of roadfails for fly calculation (Eg: 2*365/30)
            // For history it would be like if OPEN it is open, if CLOSED the date it is closed.
            unitDetailsDto.setPrimaryFlyEventUnitIds(unitNumberMap.get(key).stream().map(eventUnitIdDto -> {
                EventWorkItem eventWorkItem = eventWorkItemMap.get(eventUnitIdDto.getEvent().getUuid());
                if(Objects.nonNull(eventWorkItem) && StringUtils.isBlank(eventWorkItem.getCloseoutLocationOther())) {
                    eventUnitIdDto.setCloseOutLocation((shopLocationNamesMap.get(eventSupport.getStringFromUuid(eventWorkItem.getCloseoutLocationUuid()))));
                    eventUnitIdDto.setCloseOutDescription(eventWorkItem.getCloseoutDescription());
                } else if(Objects.nonNull(eventWorkItem)) {
                    eventUnitIdDto.setCloseOutLocation((eventWorkItem.getCloseoutLocationOther()));
                    eventUnitIdDto.setCloseOutDescription(eventWorkItem.getCloseoutDescription());
                }

                return buildPrimaryFlyEventUnitIdDto(eventUnitIdDto, roadFailEventsAssetMap, eventWorkItemMetaTagsMap, shoppingTypeSummaryMap);
            }).collect(Collectors.toList()));

            // fetch events by event type and set them to a map
            Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsHistoryMap = new HashMap<>();
            Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryHistoryMap = new HashMap<>();

            generateMapsForDLValue(historyEvents, eventWorkItemMetaTagsHistoryMap, shoppingTypeSummaryHistoryMap);

            unitDetailsDto.setEventHistory(historyEvents.stream().map(historyEvent ->
                    buildFlyEventDto(historyEvent, roadFailEventsAssetMap, eventWorkItemMap, shopLocationNamesMap,
                            eventWorkItemMetaTagsHistoryMap, shoppingTypeSummaryHistoryMap)).collect(Collectors.toList()));
            unitDetailsDto.setUnitNumber(key);

            return unitDetailsDto;
        }).collect(Collectors.toList());
    }

    private PrimaryFlyEventUnitIdDto buildPrimaryFlyEventUnitIdDto(EventUnitIdDto eventUnitIdDto, Map<UUID, List<Event>> roadFailEventsAssetMap, Map<UUID,
            List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap, Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryMap) {
        PrimaryFlyEventUnitIdDto primaryFlyEventUnitIdDto = new PrimaryFlyEventUnitIdDto();

        primaryFlyEventUnitIdDto.setEventUnitIdDto(eventUnitIdDto);
        primaryFlyEventUnitIdDto.setFlyValue(generateFlyForTheEvent(true, eventUnitIdDto.getEvent(), roadFailEventsAssetMap));
        primaryFlyEventUnitIdDto.setDlValue(generateDLForTheEvent(eventUnitIdDto.getEvent(), eventWorkItemMetaTagsMap, shoppingTypeSummaryMap));

        return primaryFlyEventUnitIdDto;
    }

    private FlyEventDto buildFlyEventDto(EventDto eventDto, Map<UUID, List<Event>> roadFailEventsAssetMap,
                                         Map<String, EventWorkItem> eventWorkItemMap, Map<String, String> shopLocationNamesMap,
                                         Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsHistoryMap,
                                         Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryHistoryMap) {
        FlyEventDto flyEventDto = new FlyEventDto();

        flyEventDto.setEvent(eventDto);
        flyEventDto.setFlyValue(generateFlyForTheEvent(false, eventDto, roadFailEventsAssetMap));
        flyEventDto.setDlValue(generateDLForTheEvent(eventDto, eventWorkItemMetaTagsHistoryMap, shoppingTypeSummaryHistoryMap));
        EventWorkItem eventWorkItem = eventWorkItemMap.get(eventDto.getUuid());
        if(Objects.nonNull(eventWorkItem) && StringUtils.isBlank(eventWorkItem.getCloseoutLocationOther())) {
            flyEventDto.setLocation(shopLocationNamesMap.get(eventSupport.getStringFromUuid(eventWorkItem.getCloseoutLocationUuid())));
            flyEventDto.setRepairDescription(eventWorkItem.getCloseoutDescription());
        } else if(Objects.nonNull(eventWorkItem)) {
            flyEventDto.setLocation(eventWorkItem.getCloseoutLocationOther());
            flyEventDto.setRepairDescription(eventWorkItem.getCloseoutDescription());
        } else {
            flyEventDto.setLocation(eventDto.getEventLocation());
        }
        flyEventDto.setRepairDate(eventDto.getEventCloseDate());

        return flyEventDto;
    }

    private void filterEventToClose(EventWorkItem eventWorkItem, ReleaseEventDto releaseEventDto,
                                    Map<UUID, List<EventWorkItem>> eventWorkItemsClosedMap, LinkedHashMap<Integer, EventRelease> eventReleaseMap) {
        Event event = eventWorkItem.getEvent();
        // IF it is MD work item type it will close the event, if it is other than MD like PC SI, FT it will clone
        if(StringUtils.equalsAnyIgnoreCase(eventWorkItem.getWorkItemType().getWorkItemCode(), WORK_ITEM_CODES_MODS_WITHOUT_MD)) {
                /*Modification modification = modificationMap.get(eventWorkItem.getReferenceId());
                if(Objects.nonNull(modification.getModificationMetricValue())) {
                    // Create new work item for duplicate mod WI, else blocks should close the event by using below check
                    // Clone work item and update event
                    cloneWorkItemV2(releaseEventDto, event, eventWorkItem, eventReleaseMap, index);
                } else {
                    closeEvent(releaseEventDto.getReleaseDateTime(), event, eventWorkItemsClosedMap);
                }*/
            cloneWorkItemV2(releaseEventDto, event, eventWorkItem, eventReleaseMap);
        } else {
            closeEvent(releaseEventDto.getReleaseDateTime(), event, eventWorkItemsClosedMap, releaseEventDto.getReleasedBy());
        }
    }

    private void closeEvent(Date eventCloseDate, Event event, Map<UUID, List<EventWorkItem>> eventWorkItemsClosedMap, String releasedBy) {
        //List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEvent_UuidAndStatusIsNot(event.getUuid(), StatusList.CLOSED.name());
        List<EventWorkItem> eventWorkItems = eventWorkItemsClosedMap.get(event.getUuid());
        if (CollectionUtils.isEmpty(eventWorkItems)) {
            event.setEventCloseDate(eventCloseDate);
            event.setStatus(StatusList.CLOSED.name());
            event.setLastUpdatedBy(releasedBy);
            event.setLastUpdatedDate(new Date());
            eventRepository.save(event);
        }
    }

    private String generateFlyForTheEvent(boolean primaryFlag, EventDto eventDto, Map<UUID, List<Event>> roadFailEventsAssetMap) {
        if(primaryFlag) {
            UUID assetUuid = eventSupport.getUuidFromString(eventDto.getAssetUuid());
            int noOfAssetRoadFailEvents = 0;
            if(roadFailEventsAssetMap.containsKey(assetUuid)) {
                noOfAssetRoadFailEvents = roadFailEventsAssetMap.get(assetUuid).size();
            }
            Double flyCalculation = eventsUtils.round(noOfAssetRoadFailEvents *(NUMBER_365/TIME_PERIOD_MORNING_REPORT_SHOP), NUMBER_ONE);
            return flyCalculation.toString();
        } else {
            if(StringUtils.equalsAny(eventDto.getStatus(), StatusList.OPEN.name(), StatusList.SHOPPED.name())) {
                return eventDto.getStatus();
            } else {
                /*SimpleDateFormat sdf = new SimpleDateFormat("MM/dd");
                return sdf.format(eventDto.getEventCloseDate());*/
                return eventDto.getEventCloseDate().toString();
            }
        }
    }

    private String generateDLForTheEvent(EventDto eventDto, Map<UUID,
            List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap,
                                         Map<UUID, List<ShoppingTypeSummary>> shoppingTypeSummaryMap) {
        String eventTypeCode = eventDto.getEventType().getEventTypeCode();
        if (StringUtils.equals(eventTypeCode, ROAD_FAIL_EVENT_TYPE_CODE)) {
            /*List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                    .findAllByEventAndMetaTagCodeAndStatusAndDeleted(eventSupport.getUuidFromString(eventDto.getUuid()),
                            eventSupport.getUuidFromString(railRoadDefectLevelMetaTagCodeUuid), StatusList.Active.name(), false);*/
            List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsMap.get(eventSupport.getUuidFromString(eventDto.getUuid()));
            if(CollectionUtils.isEmpty(eventWorkItemMetaTags)) {
                return EMPTY_STRING;
            } else {
                return eventWorkItemMetaTags.get(0).getMetaTagText();
            }
        } else if (StringUtils.equals(eventTypeCode, EVENT_TYPE_CODE_SHOPPING)) {
            /*List<ShoppingType> shoppingTypes = shoppingTypeWorkItemRepository
                    .findPrimaryShoppingTypeByEventUuid(eventSupport.getUuidFromString(eventDto.getUuid()), true);*/
            List<ShoppingTypeSummary> shoppingTypeSummaryList = shoppingTypeSummaryMap.get(eventSupport.getUuidFromString(eventDto.getUuid()));
            if(CollectionUtils.isEmpty(shoppingTypeSummaryList)) {
                return EMPTY_STRING;
            } else {
                return shoppingTypeSummaryList.get(0).getShoppingTypeCode();
            }
        } else if (StringUtils.equals(eventTypeCode, EVENT_TYPE_CODE_UNSCHEDULED)) {
            return UNSC;
        } else if (StringUtils.equals(eventTypeCode, DYNBRAKE_EVENT_TYPE_CODE)) {
            return DYN;
        } else {
            return EMPTY_STRING;
        }
    }

    private Set<Event> getDSFEventsWithAsset(String assetUuid) {
        // Fetch events with asset_uuid and status close and DSF type events within 12 hrs
        Set<Event> closedEvents = getClosedDSFEvents(assetUuid);

        // Fetch all open DSF events
        Set<Event> openEvents = getOpenDSFEvents(assetUuid);
        openEvents.addAll(closedEvents);
        return openEvents;
    }

    private Set<Event> getOpenDSFEvents(String assetUuid) {
        Set<Event> openEvents = eventRepository.findAllByAssetAndEventTypeAndStatusAndCloseOutLocationNotNull(eventSupport.getUuidFromString(
                assetUuid), EVENT_TYPE_CODE_DSF, StatusList.OPEN.name());
        return openEvents;
    }

    private Set<Event> getClosedDSFEvents(String assetUuid) {
        Set<Event> closedEvents = eventRepository.findAllByAssetAndEventTypeAndStatusAndDatesAndCloseOutLocationNotNull(eventSupport.getUuidFromString(
                assetUuid), EVENT_TYPE_CODE_DSF, StatusList.CLOSED.name(), new Date(
                new Date().getTime() - TWENTY_FOUR_HOURS_MILLISECONDS/2), new Date());
        return closedEvents;
    }

    private void reOpenDSFEvent(UnitToShopLocationDto unitToShopLocationDto) {
        Set<Event> closedDSFEvents = getClosedDSFEvents(unitToShopLocationDto.getEventDto().getAssetUuid());
        if (CollectionUtils.isNotEmpty(closedDSFEvents)) {
            Event dsfEvent = closedDSFEvents.stream().findFirst().get();
            dsfEvent.setStatus(StatusList.OPEN.name());
            dsfEvent.setEventCloseDate(null);
            dsfEvent.setLastUpdatedBy(unitToShopLocationDto.getEventDto().getCreatedBy());
            dsfEvent.setLastUpdatedDate(new Date());

            EventWorkItem dsfEventWorkItem = eventWorkItemRepository.findByEventWorkItemId(dsfEvent.getEventWorkItemId());
            dsfEventWorkItem.setWorkItemDate(unitToShopLocationDto.getShoppedDateTime());
            dsfEventWorkItem.setStatus(StatusList.OPEN.name());
            dsfEventWorkItem.setClosedBy(null);
            dsfEventWorkItem.setCloseoutDate(null);
            dsfEventWorkItem.setCloseoutDescription(null);
            dsfEventWorkItem.setLastUpdatedBy(unitToShopLocationDto.getEventDto().getCreatedBy());
            dsfEventWorkItem.setLastUpdatedDate(new Date());

            eventWorkItemRepository.save(dsfEventWorkItem);
            eventRepository.save(dsfEvent);
        }
    }

    private void closeDSFEvent(String assetUuid, String closedBy, Date closeOutDate, String releaseDescription, String closeOutLocationUuid) {
        Set<Event> openDSFEvents = getOpenDSFEvents(assetUuid);
        if (CollectionUtils.isNotEmpty(openDSFEvents)) {
            Event dsfEvent = openDSFEvents.stream().findFirst().get();
            dsfEvent.setStatus(StatusList.CLOSED.name());
            dsfEvent.setEventCloseDate(closeOutDate);
            dsfEvent.setLastUpdatedBy(closedBy);
            dsfEvent.setLastUpdatedDate(new Date());

            EventWorkItem dsfEventWorkItem = eventWorkItemRepository.findByEventWorkItemId(dsfEvent.getEventWorkItemId());
            dsfEventWorkItem.setStatus(StatusList.CLOSED.name());
            dsfEventWorkItem.setClosedBy(closedBy);
            dsfEventWorkItem.setCloseoutDate(closeOutDate);
            dsfEventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(closeOutLocationUuid));
            dsfEventWorkItem.setCloseoutDescription(releaseDescription);
            dsfEventWorkItem.setLastUpdatedBy(closedBy);
            dsfEventWorkItem.setLastUpdatedDate(new Date());

            eventWorkItemRepository.save(dsfEventWorkItem);
            eventRepository.save(dsfEvent);
        }
    }

    private EventWorkItem cloneWorkItem(ReleaseEventDto releaseEventDto, EventWorkItem eventWorkItem) {

        Event event = eventWorkItem.getEvent();

        // Create EventWorkItem
        EventWorkItem newEventWorkItem = new EventWorkItem();
        newEventWorkItem.setEvent(event);
        newEventWorkItem.setWorkItemType(eventWorkItem.getWorkItemType());
        newEventWorkItem.setWorkItemDescription(eventWorkItem.getWorkItemDescription());
        newEventWorkItem.setWorkItemDate(eventWorkItem.getWorkItemDate());
        newEventWorkItem.setWorkItemMetricUuid(eventWorkItem.getWorkItemMetricUuid());
        newEventWorkItem.setStatus(StatusList.OPEN.name());
        newEventWorkItem.setDeleted(false);
        newEventWorkItem.setCreatedBy(releaseEventDto.getReleasedBy());
        newEventWorkItem.setLastUpdatedBy(releaseEventDto.getReleasedBy());
        newEventWorkItem.setReferenceId(eventWorkItem.getReferenceId());

        EventWorkItem savedEventWorkItem = eventWorkItemRepository.save(newEventWorkItem);

        eventWorkItem.setStatus(StatusList.CLOSED.name());
        //eventWorkItem.setCloseoutDescription(releaseEventDto.getReleaseDescription());
        eventWorkItem.setCloseoutDate(releaseEventDto.getReleaseDateTime());
        eventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(releaseEventDto.getReleasedLocationUuid()));
        eventWorkItem.setLastUpdatedBy(releaseEventDto.getReleasedBy());
        eventWorkItem.setClosedBy(releaseEventDto.getReleasedBy());
        eventWorkItem.setLastUpdatedDate(new Date());
        eventWorkItem.setDuplicateEventWorkItemId(null);
        eventWorkItemRepository.save(eventWorkItem);

        // Update event, check if the primary work item's event is same as this or not
        if(event.getEventWorkItemId().equals(eventWorkItem.getEventWorkItemId())) {
            event.setEventCloseDate(null);
            event.setStatus(StatusList.OPEN.name());
            event.setEventWorkItemId(savedEventWorkItem.getEventWorkItemId());
            event.setLastUpdatedDate(new Date());
            event.setLastUpdatedBy(releaseEventDto.getReleasedBy());

            eventRepository.save(event);
        }

        return savedEventWorkItem;
    }

    private void cloneWorkItemV2(ReleaseEventDto releaseEventDto, Event event, EventWorkItem eventWorkItem, LinkedHashMap<Integer, EventRelease> eventReleaseMap) {
        // Create EventWorkItem
        EventWorkItem newEventWorkItem = new EventWorkItem();
        newEventWorkItem.setEvent(eventWorkItem.getEvent());
        newEventWorkItem.setWorkItemType(eventWorkItem.getWorkItemType());
        newEventWorkItem.setWorkItemDescription(eventWorkItem.getWorkItemDescription());
        newEventWorkItem.setWorkItemDate(eventWorkItem.getWorkItemDate());
        newEventWorkItem.setWorkItemMetricUuid(eventWorkItem.getWorkItemMetricUuid());
        newEventWorkItem.setStatus(StatusList.OPEN.name());
        newEventWorkItem.setDeleted(false);
        newEventWorkItem.setCreatedBy(releaseEventDto.getReleasedBy());
        newEventWorkItem.setLastUpdatedBy(releaseEventDto.getReleasedBy());
        newEventWorkItem.setReferenceId(eventWorkItem.getReferenceId());

        //EventWorkItem savedEventWorkItem = eventWorkItemRepository.save(newEventWorkItem);

        eventWorkItem.setStatus(StatusList.CLOSED.name());
        eventWorkItem.setCloseoutDescription(releaseEventDto.getReleaseDescription());
        eventWorkItem.setCloseoutDate(releaseEventDto.getReleaseDateTime());
        eventWorkItem.setCloseoutLocationUuid(eventSupport.getUuidFromString(releaseEventDto.getReleasedLocationUuid()));
        eventWorkItem.setLastUpdatedBy(releaseEventDto.getReleasedBy());
        eventWorkItem.setClosedBy(releaseEventDto.getReleasedBy());
        eventWorkItem.setLastUpdatedDate(new Date());
        eventWorkItem.setDuplicateEventWorkItemId(null);
        //eventWorkItemRepository.save(eventWorkItem);

        //event.setEventWorkItemId(savedEventWorkItem.getEventWorkItemId());
        // Update event, check if the primary work item's event is same as this or not
        if(event.getEventWorkItemId().equals(eventWorkItem.getEventWorkItemId())) {
            event.setEventCloseDate(null);
            event.setStatus(StatusList.OPEN.name());
            event.setLastUpdatedDate(new Date());
            event.setLastUpdatedBy(releaseEventDto.getReleasedBy());
        }

        //eventRepository.save(event);
        EventRelease eventRelease = new EventRelease();
        eventRelease.setEvent(event);
        eventRelease.setOldEventWorkItem(eventWorkItem);
        eventRelease.setNewEventWorkItem(newEventWorkItem);
        eventReleaseMap.put(eventReleaseMap.size()+1, eventRelease);
    }

    private EventWorkItem cloneWorkItemV3(EventWorkItem eventWorkItem) {

        Event event = eventWorkItem.getEvent();

        // Create EventWorkItem
        EventWorkItem newEventWorkItem = new EventWorkItem();
        newEventWorkItem.setEvent(event);
        newEventWorkItem.setWorkItemType(eventWorkItem.getWorkItemType());
        newEventWorkItem.setWorkItemDescription(eventWorkItem.getWorkItemDescription());
        newEventWorkItem.setWorkItemDate(eventWorkItem.getWorkItemDate());
        newEventWorkItem.setWorkItemMetricUuid(eventWorkItem.getWorkItemMetricUuid());
        newEventWorkItem.setStatus(StatusList.OPEN.name());
        newEventWorkItem.setDeleted(false);
        newEventWorkItem.setCreatedBy(eventWorkItem.getLastUpdatedBy());
        newEventWorkItem.setLastUpdatedBy(eventWorkItem.getLastUpdatedBy());
        newEventWorkItem.setReferenceId(eventWorkItem.getReferenceId());

        EventWorkItem savedEventWorkItem = eventWorkItemRepository.save(newEventWorkItem);

        // Update event, check if the primary work item's event is same as this or not
        if(event.getEventWorkItemId().equals(eventWorkItem.getEventWorkItemId())) {
            event.setEventWorkItemId(savedEventWorkItem.getEventWorkItemId());
            event.setStatus(StatusList.OPEN.name());
            event.setLastUpdatedDate(new Date());
            event.setLastUpdatedBy(eventWorkItem.getLastUpdatedBy());
        }

        eventRepository.save(event);

        return savedEventWorkItem;
    }

    private void filterWithShoppingTypes(List<EventWorkItem> openWorkItemsToAssociateToShopping, List<ShoppingType> shoppingTypes, EventWorkItem modificationEventWorkItem) {
        List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository
                .findAllByReferenceId(modificationEventWorkItem.getEvent().getReferenceId());

        if (CollectionUtils.isNotEmpty(shoppingTypeWorkItems)) {
            List<ShoppingType> modificationShoppingTypes = shoppingTypeWorkItems.stream().map(
                    ShoppingTypeWorkItem::getShoppingType).collect(Collectors.toList());
            if (CollectionUtils.containsAny(shoppingTypes, modificationShoppingTypes)) {
                openWorkItemsToAssociateToShopping.add(modificationEventWorkItem);
            }
        }
    }

    private MorningReportFleetInventoryResponseDto inventoryListBuild(List<AssetOwnerDto> assetOwnerList,String organization,String orderNumber,String modelCode,long inServiceUnitsCount,Set<UUID> assetUuids){
        MorningReportFleetInventoryResponseDto inventoryDetails = new MorningReportFleetInventoryResponseDto();
        inventoryDetails.setOrganization(organization);
        inventoryDetails.setModel(modelCode);
        inventoryDetails.setOrderNumber(orderNumber);
        inventoryDetails.setTotalUnits(assetOwnerList.size());
        inventoryDetails.setTotalInService((int) inServiceUnitsCount);
        if(CollectionUtils.isNotEmpty(assetOwnerList)) {
            inventoryDetails.setFirstUnit(assetOwnerList.stream().findFirst().get().getUnitId());
            inventoryDetails.setLastUnit(assetOwnerList.stream().skip(assetOwnerList.size()-1)
                    .findFirst().get().getUnitId());
        }
        inventoryDetails.setTotalFailures(assetUuids.size());
        return inventoryDetails;
    }
    private MorningReportShopResponseDto morningReportShopResponseBuild(List<CurrentShoppedUnitsDto> currentShoppedUnits,List<ShopReleaseUnitDto> yesterdayReleases,Date yesterdayStartDate, Date currentStartDate,List<ShopReleaseUnitDto> todayReleases, MorningReportShopRequestDto morningReportShopRequestDto, Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap,Date currentDate){

        MorningReportShopResponseDto morningReportShopResponse = new MorningReportShopResponseDto();
        morningReportShopResponse.setCurrentShoppedUnits(currentShoppedUnits);
        morningReportShopResponse.setYesterdayReleases(yesterdayReleases);
        morningReportShopResponse.setTodayReleases(todayReleases);
        morningReportShopResponse.setYesterdayScoreCard(generateScoreCard(yesterdayStartDate, currentStartDate,
                morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap));
        morningReportShopResponse.setCurrentScoreCard(generateScoreCard(currentStartDate, currentDate,
                morningReportShopRequestDto.getShopLocationUuid(), predictMetaTagCodesMap));
        return morningReportShopResponse;
    }
    private ScoreCardDto buildScoreCardDto(Set<Event> shoppedEventsBeforeStartDate, Set<Event> closedEventsCreatedBeforeStartDate, Set<Event> shoppedEventsBetweenDates, Set<Event> releasedEventsBetweenDates,Set<Event> predictedEvents, List<Event> predictionEventsWithoutReleased){
        ScoreCardDto scoreCardDto = new ScoreCardDto();

        scoreCardDto.setMorningShopCount(shoppedEventsBeforeStartDate.size()+closedEventsCreatedBeforeStartDate.size());
        scoreCardDto.setUnitsShopped(shoppedEventsBetweenDates.size());
        scoreCardDto.setUnitsReleased(releasedEventsBetweenDates.size());
        scoreCardDto.setUnitsPredicted(predictedEvents.size());
        //final shop count -> mrng shop count + units shopped - units released
        scoreCardDto.setEndShopCount(scoreCardDto.getMorningShopCount()+scoreCardDto.getUnitsShopped()-scoreCardDto.getUnitsReleased());
        scoreCardDto.setPredictedUnitsNotReleased(predictionEventsWithoutReleased.size());
        releasedEventsBetweenDates.retainAll(predictedEvents);
        scoreCardDto.setExtraReleases(releasedEventsBetweenDates.size());
        return scoreCardDto;
    }

    public EventsImportRecordsDto importExcelFile(MultipartFile multipartFile) throws IOException, ParseException {
        if (ExcelFileUpload.isValidFile(multipartFile)) {
            List<EventImportDto> eventImportDtoList = ExcelFileUpload.getCustomersDataFromExcel(multipartFile.getInputStream());
            return importEvents(eventImportDtoList); // fetching with event instead of workitem and meta tag during create
        }
        return null;
    }

    public EventsImportRecordsDto importBnsfExcelFile(MultipartFile multipartFile) throws IOException {
        if (ExcelFileUpload.isValidFile(multipartFile)) {
            ExcelToJSONConverter excelToJSONConverter = new ExcelToJSONConverter();
            List<EventImportDto> eventImportDtoList = excelToJSONConverter.importExcel2JSON(multipartFile.getInputStream());
            return importEvents(eventImportDtoList); // fetching with event instead of workitem and meta tag during create
        } else {
            throw new ValidationException(EXCEL_IMPROPER_FORMAT);
        }
    }

    private EventsImportRecordsDto importEvents(List<EventImportDto> eventImportDtoList) {
        Map<String, UUID> unitIdMap = eventsSupport.getUnitAssetUuidMap();
        Map<String, EventType> eventTypeMap = new HashMap<>();
        Map<String, String> shopLocationNamesMap = new HashMap<>();
        Map<Integer, String> shopLocationMaintLocIdMap = new HashMap<>();
        eventsSupport.getAllShopLocations().forEach(shopLocationDto -> {
            shopLocationNamesMap.put(shopLocationDto.getName(), shopLocationDto.getUuid());
            shopLocationMaintLocIdMap.put(shopLocationDto.getMaintLocIdXRef(), shopLocationDto.getName());
        });

        eventTypeRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(eventType -> eventTypeMap.put(eventType.getEventTypeCode(), eventType));

        Map<String, MetaTagCodeDto> metaTagCodeDtoMap = eventsSupport.fetchMetaTagCodesByMetaShortName(
                List.of(META_TAG_CUSTFAIL_SHORT_NAME, META_TAG_FAILOLD_SHORT_NAME, META_TAG_TRACKING_SHORT_NAME)).stream().collect(Collectors.toMap(MetaTagCodeDto::getTag, Function.identity()));

        List<EventImportStatusDto> eventImportStatusDtoList = new ArrayList<>();
        AtomicInteger savedRecordsCount = new AtomicInteger();
        AtomicInteger unsavedRecordsCount = new AtomicInteger();

        if (CollectionUtils.isNotEmpty(eventImportDtoList)) {
            eventImportDtoList.stream().forEach(eventImportDto -> {
                EventImportStatusDto eventImportStatusDto = new EventImportStatusDto();
                try {
                    // validate EventImportDto
                    validateEventImportDto(eventImportDto, metaTagCodeDtoMap);
                    List<EventTypeParameters> eventTypeParameters = eventTypeParametersRepository.findAllByStatusAndDeletedAndEventTypeParameter(StatusList.Active.name(), false, EXCEL_IMPORT);
                    Map<String, String> eventTypeCodeParameterValueMap = new HashMap<>();

                    List<String> allowedEventTypeCodes = eventTypeParameters.stream().map(eventTypeParameter ->
                    {
                        eventTypeCodeParameterValueMap.put(eventTypeParameter.getEventType().getEventTypeCode(), eventTypeParameter.getEventTypeValue());
                        return eventTypeParameter.getEventType().getEventTypeCode();
                    }).toList();

                    String[] eventTypeCodesArray = !allowedEventTypeCodes.isEmpty()
                            ? allowedEventTypeCodes.toArray(new String[0])
                            : new String[0];

                    if (StringUtils.isNotBlank(eventImportDto.getUnitId()) && StringUtils.equalsAny(eventImportDto
                            .getEventTypeCode(), eventTypeCodesArray) && unitIdMap.containsKey(eventImportDto.getUnitId())) {

                    //Set createdBy and closedBy
                    if (StringUtils.isBlank(eventImportDto.getCreatedUserId())) {
                        eventImportDto.setCreatedUserId(DEFAULT_USER);
                    }

                    if (StringUtils.isBlank(eventImportDto.getReleaseUserId())) {
                        eventImportDto.setReleaseUserId(DEFAULT_USER);
                    }

                    Event existingEvent = eventRepository.findFirstByAssetUuidAndEventDateAndEventType_EventTypeCodeAndDeleted(
                            unitIdMap.get(eventImportDto.getUnitId()), eventImportDto.getFailureDateTime(), eventImportDto.getEventTypeCode(), false);

                    if (Objects.nonNull(existingEvent)) { // update
                        Event event = eventRepository.save(eventSupport.updateEventsImport(eventImportDto, existingEvent));

                        if(Objects.nonNull(existingEvent.getEventWorkItemId())) {
                            EventWorkItem existingEvenWorkItem = eventWorkItemRepository.findByEventWorkItemId(existingEvent.getEventWorkItemId());
                            EventWorkItem eventWorkItem = eventWorkItemRepository.save(eventWorkItemSupport.updateEventWorkItemImport(eventImportDto, event, shopLocationNamesMap, shopLocationMaintLocIdMap, existingEvenWorkItem));

                            if (StringUtils.isNotBlank(eventImportDto.getComment())) {
                                eventCommentsRepository.save(eventCommentsSupport.buildEventComment(eventImportDto.getComment(), eventWorkItem));
                            }
                        } else {
                            EventWorkItem mappedWorkItem = eventWorkItemSupport.mapEventWorkItemImport(eventImportDto, event, shopLocationNamesMap, shopLocationMaintLocIdMap);

                            // #1209 Add selectable events to an existing open shopping event.
                            linkShoppingEventIfApplicable(event, mappedWorkItem);

                            EventWorkItem eventWorkItem = eventWorkItemRepository.save(mappedWorkItem);

                            event.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
                            eventRepository.save(event);
                            // Save comments and metaTagCodes
                            saveCommentsAndMetaTagCodes(eventImportDto, eventWorkItem, metaTagCodeDtoMap, eventTypeCodeParameterValueMap, event);
                        }
                    } else { //create
                        Event event = eventRepository.save(excelSupport.mapEventsImport(eventImportDto, unitIdMap, eventTypeMap));
                        EventWorkItem mappedWorkItem = eventWorkItemSupport.mapEventWorkItemImport(eventImportDto, event, shopLocationNamesMap, shopLocationMaintLocIdMap);

                            // #1209 Add selectable events to an existing open shopping event.
                            linkShoppingEventIfApplicable(event, mappedWorkItem);

                            EventWorkItem eventWorkItem = eventWorkItemRepository.save(mappedWorkItem);

                            event.setEventWorkItemId(eventWorkItem.getEventWorkItemId());
                            event.setXRefHistoryId(eventImportDto.getXRefHistoryId());
                            eventRepository.save(event);

                            // Save comments and metaTagCodes
                            saveCommentsAndMetaTagCodes(eventImportDto, eventWorkItem, metaTagCodeDtoMap, eventTypeCodeParameterValueMap, event);
                        }
                        eventImportStatusDto.setEventImportDto(eventImportDto);
                        eventImportStatusDto.setImportStatus(true);
                        savedRecordsCount.getAndIncrement();
                        eventImportStatusDtoList.add(eventImportStatusDto);
                    } else {
                        eventImportStatusDto.setEventImportDto(eventImportDto);
                        eventImportStatusDto.setImportStatus(false);
                        if (StringUtils.isBlank(eventImportDto.getUnitId())) {
                            eventImportStatusDto.setCause(IMPORT_CAUSE_UNIT_ID);
                        } else if(!StringUtils.equalsAnyIgnoreCase(eventImportDto.getEventTypeCode(), eventTypeCodesArray)) {
                            eventImportStatusDto.setCause(String.format(IMPORT_CAUSE_EVENT_TYPE, Arrays.toString(eventTypeCodesArray)));
                        } else {
                            eventImportStatusDto.setCause(IMPORT_CAUSE_MISSING_UNIT);
                        }
                        unsavedRecordsCount.getAndIncrement();
                        eventImportStatusDtoList.add(eventImportStatusDto);
                    }
                } catch (Exception e) {
                    eventImportStatusDto.setEventImportDto(eventImportDto);
                    eventImportStatusDto.setImportStatus(false);
                    eventImportStatusDto.setCause(ExceptionUtils.getRootCause(e).getMessage());
                    unsavedRecordsCount.getAndIncrement();
                    eventImportStatusDtoList.add(eventImportStatusDto);
                }
            });

        }
        return mapToEventsImportRecords(eventImportStatusDtoList, savedRecordsCount, unsavedRecordsCount);
    }


    private void validateEventImportDto(EventImportDto eventImportDto, Map<String, MetaTagCodeDto> metaTagCodeDtoMap) {
        // Date validation
         if(ObjectUtils.isEmpty(eventImportDto.getFailureDateTime())){
             throw new ValidationException(FAILURE_DATE_SHOULD_NOT_NULL);
         }
        if(ObjectUtils.isNotEmpty(eventImportDto.getReleaseDateTime())) {
            validateReleaseDate(eventImportDto);
        }
          validateDateRange(eventImportDto.getFailureDateTime(),true);

        if (eventImportDto.getFailureDateTime() != null && eventImportDto.getReleaseDateTime() != null
                && eventImportDto.getFailureDateTime().after(eventImportDto.getReleaseDateTime())) {
            throw new IllegalArgumentException(FAILURE_DATE_AFTER_RELEASE_DATE);
        }
        if(ObjectUtils.isNotEmpty(eventImportDto.getReleaseDateTime())) {
            validateDateRange(eventImportDto.getReleaseDateTime(),false);
        }

        // Meta tag validations
        if (StringUtils.isNotBlank(eventImportDto.getFailureTag()) && !metaTagCodeDtoMap.containsKey(eventImportDto.getFailureTag())) {
            throw new IllegalArgumentException(String.format(INVALID_FAILURE_TAG, eventImportDto.getFailureTag()));
        }
        if(StringUtils.isNotBlank(eventImportDto.getFailureTag()) && ObjectUtils.isEmpty(metaTagCodeDtoMap.get(eventImportDto.getFailureTag()).getParentUuid())) {
            throw new ValidationException(INVALID_FAILURE_CODE);
        }
        if(StringUtils.isBlank(eventImportDto.getFailureDescription())){
            throw new ValidationException(INVALID_FAILURE_DESCRIPTION);
        }
        if(StringUtils.isBlank(eventImportDto.getFailureLocation())) {
            throw new ValidationException(INVALID_FAILURE_LOCATION);
        }
    }

    private void saveCommentsAndMetaTagCodes(EventImportDto eventImportDto, EventWorkItem eventWorkItem,
                                             Map<String, MetaTagCodeDto> metaTagCodeDtoMap, Map<String, String>
                                             eventTypeCodeParameterValueMap, Event event) {

        if(!eventTypeCodeParameterValueMap.get(event.getEventType().getEventTypeCode()).equalsIgnoreCase(NO_METATAGS)) {
            if (StringUtils.isNotBlank(eventImportDto.getComment())) {
                eventCommentsRepository.save(eventCommentsSupport.buildEventComment(eventImportDto.getComment(), eventWorkItem));
            }
            if (StringUtils.isNotBlank(eventImportDto.getRrDefectLevel())) {
                saveMetaTag(eventWorkItem, metaTagCodeDtoMap.get(RR_DEFECT_LEVEL_TAG), eventImportDto.getRrDefectLevel(),
                        eventImportDto.getCreatedUserId());
            }
            if (StringUtils.isNotBlank(eventImportDto.getRrFailCode())) {
                saveMetaTag(eventWorkItem, metaTagCodeDtoMap.get(RR_FAILURE_CODE_TAG), eventImportDto.getRrFailCode(),
                        eventImportDto.getCreatedUserId());
            }
            if (StringUtils.isNotBlank(eventImportDto.getFailureTag())) {
                saveMetaTag(eventWorkItem, metaTagCodeDtoMap.get(eventImportDto.getFailureTag()), null, eventImportDto.getCreatedUserId());
            }
            if (StringUtils.isNotBlank(eventImportDto.getRrUniqueIdentifier())) {
                saveMetaTag(eventWorkItem, metaTagCodeDtoMap.get(RR_UNIQUE_IDENTIFIER_TAG), eventImportDto.getRrUniqueIdentifier(),
                        eventImportDto.getCreatedUserId());
            }
        }
    }

    private void linkShoppingEventIfApplicable(Event event, EventWorkItem workItem) {
        WorkItemType workItemType = event.getEventType().getWorkItemType();
        if (workItemType.getShoppingTask()
                && !StringUtils.equalsIgnoreCase(workItemType.getCreateDuringShopping(),
                CreateDuringShopping.SelectEvent.name())) {
            Event shoppingEvent = eventRepository.findByStatusAndAssetUuidAndEventType_EventTypeCode(
                    StatusList.SHOPPED.name(), event.getAssetUuid(), EVENT_TYPE_CODE_SHOPPING);
            if (ObjectUtils.isNotEmpty(shoppingEvent)) {
                workItem.setShoppingEvent(shoppingEvent);
            }
        }
    }

    private void saveMetaTag(EventWorkItem eventWorkItem, MetaTagCodeDto metaTagCodeDto, String value, String createdUserId) {
        if (ObjectUtils.isNotEmpty(metaTagCodeDto)) {
            eventWorkItemMetaTagsRepository.save(
                    metaTagCodeSupport.prepareEventWorkItemMetaTags(eventWorkItem, metaTagCodeDto.getUuid(), value,
                            createdUserId));
        }
    }

    private EventsImportRecordsDto updateEventForCPKC(List<EventImportDto> eventImportDtoList) {

        Map<String, String> shopLocationNamesMap = new HashMap<>();
        eventsSupport.getAllShopLocations().forEach(shopLocationDto -> shopLocationNamesMap.put(
                shopLocationDto.getName(), shopLocationDto.getUuid()));
        Map<String, MetaTagCodeDto> custFailMap = eventsSupport.fetchMetaTagCodesByMetaShortName(
                List.of(META_TAG_CUSTFAIL_SHORT_NAME)).stream().collect(Collectors.toMap(MetaTagCodeDto::getTag, Function.identity()));
        Map<String, EventImportDto> xRefHistoryIdMap = new HashMap<>();
        List<Event> existingEvents = eventRepository.findAllByxRefHistoryIdIn(eventImportDtoList.stream().map(EventImportDto::getXRefHistoryId).toList());
        eventImportDtoList.forEach(eventImportDto -> xRefHistoryIdMap.put(eventImportDto.getXRefHistoryId(), eventImportDto));
        List<EventImportStatusDto> records = new ArrayList<>();
        AtomicInteger savedRecordsCount = new AtomicInteger();
        AtomicInteger unsavedRecordsCount = new AtomicInteger();
        List<String> notificationIdsList = new ArrayList<>();
        existingEvents.forEach(existingEvent -> {
            EventImportStatusDto eventImportStatusDto = new EventImportStatusDto();
                 try {
                     if (xRefHistoryIdMap.containsKey(existingEvent.getXRefHistoryId())) {
                         notificationIdsList.add(existingEvent.getXRefHistoryId());
                         EventImportDto eventImportDto = xRefHistoryIdMap.get(existingEvent.getXRefHistoryId());
                         EventWorkItem existingEvenWorkItem = eventWorkItemRepository.findByEventWorkItemId(existingEvent.getEventWorkItemId());
                         Event event = eventRepository.save(eventSupport.updateEventsImportForCPKC(eventImportDto, existingEvent));
                         EventWorkItem eventWorkItem = eventWorkItemRepository.save(eventWorkItemSupport.updateEventWorkItemImportForCpkc(eventImportDto, event, shopLocationNamesMap, existingEvenWorkItem));

                         if (StringUtils.isNotBlank(eventImportDto.getComment())) {
                             eventCommentsRepository.save(eventCommentsSupport.buildEventComment(eventImportDto.getComment(), eventWorkItem));
                         }

                         if (StringUtils.isNotBlank(eventImportDto.getRrFailCode())) {
                             MetaTagCodeDto metaTagCodeDto = custFailMap.get(RR_FAILURE_CODE_TAG);
                             eventWorkItemMetaTagsRepository.save(metaTagCodeSupport.prepareEventWorkItemMetaTags(eventWorkItem,
                                     metaTagCodeDto.getUuid(), eventImportDto.getRrFailCode(), eventWorkItem.getCreatedBy()));
                         }
                         eventImportStatusDto.setEventImportDto(eventImportDto);
                         eventImportStatusDto.setImportStatus(true);

                         savedRecordsCount.getAndIncrement();
                         records.add(eventImportStatusDto);
                     }
                 }
            catch (Exception e) {
                e.printStackTrace();
                eventImportStatusDto.setEventImportDto(xRefHistoryIdMap.get(existingEvent.getXRefHistoryId()));
                eventImportStatusDto.setImportStatus(false);
                eventImportStatusDto.setCause(ExceptionUtils.getRootCause(e).getMessage());

                unsavedRecordsCount.getAndIncrement();
                records.add(eventImportStatusDto);
            }
        });
        /*List<String> failednotificationIds = xRefHistoryIdMap.keySet().stream().filter(notificationId-> !notificationIdsList.contains(notificationId)).toList();
        List<EventImportDto> failedEventsImports = failednotificationIds.stream().map(notificationId->xRefHistoryIdMap.get(notificationId)).collect(Collectors.toList());
        unsavedRecords.stream().forEach(eventImportDto -> failedEventsImports.add(eventImportDto));
        return mapEventsImportDtotoEventsImportFailedRecords(failedEventsImports, (long) eventImportDtoList.size());*/

        return mapToEventsImportRecords(records, savedRecordsCount, unsavedRecordsCount);
    }
    public EventsImportRecordsDto importUpExcelFile(MultipartFile multipartFile) throws IOException {
        if (ExcelFileUpload.isValidFileUP(multipartFile)) {
            UpExcelToJsonConverter upExcelToJsonConverter = new UpExcelToJsonConverter();
            List<EventImportDto> eventImportDtoList = upExcelToJsonConverter.importExcel2JSON(multipartFile);
            return  importEvents(eventImportDtoList); // fetching with event instead of workitem and meta tag during create
        } else {
            throw new ValidationException(EXCEL_IMPROPER_FORMAT);
        }
    }

    public EventsImportRecordsDto iW29ImportExcelFile(MultipartFile multipartFile) throws IOException {
        if (ExcelFileUpload.isValidFile(multipartFile)) {
            IW29ExcelToJsonConverter iw29ExcelToJsonConverter = new IW29ExcelToJsonConverter();
            List<EventImportDto> eventImportDtoList = iw29ExcelToJsonConverter.importExcel2JSON(multipartFile.getInputStream());
            return importEvents(eventImportDtoList); // create scenario
        } else {
            throw new ValidationException(EXCEL_IMPROPER_FORMAT);
        }
    }
    public EventsImportRecordsDto iW69ImportExcelFile(MultipartFile multipartFile) throws IOException {
        if (ExcelFileUpload.isValidFile(multipartFile)) {
            IW69ExcelToJsonConverter iw69ExcelToJsonConverter = new IW69ExcelToJsonConverter();
            List<EventImportDto> eventImportDtoList = iw69ExcelToJsonConverter.importExcel2JSON(multipartFile.getInputStream());
            return updateEventForCPKC(eventImportDtoList); // update scenario or closeout scenario
        } else {
            throw new ValidationException(EXCEL_IMPROPER_FORMAT);
        }
    }

    public void incorrectShoppingHandling(UUID shoppingEventUuid, String deletedBy) {
        // Fetch shopping Event by uuid and set it to deleted
        try {
            Event shoppingEvent = eventRepository.findByUuid(shoppingEventUuid);
            shoppingEvent.setStatus(StatusList.DELETED.name());
            shoppingEvent.setLastUpdatedDate(new Date());
            shoppingEvent.setDeleted(true);
            shoppingEvent.setLastUpdatedBy(deletedBy);
            eventRepository.save(shoppingEvent);

            // Fetch shopping work item and set it to delete.
            Optional<EventWorkItem> optionalEventWorkItem = eventWorkItemRepository.findById(shoppingEvent.getEventWorkItemId());
            if (optionalEventWorkItem.isPresent()) {
                EventWorkItem eventWorkItem = optionalEventWorkItem.get();
                eventWorkItem.setStatus(StatusList.DELETED.name());
                eventWorkItem.setLastUpdatedDate(new Date());
                eventWorkItem.setDeleted(true);
                eventWorkItem.setLastUpdatedBy(deletedBy);
                eventWorkItemRepository.save(eventWorkItem);
            }

            // Fetch open work items linked to that shopping event  --- Do we need to add deferred as well?
            List<EventWorkItem> openEventWorkItems = eventWorkItemRepository.findByShoppingEventAndStatusIgnoreCase(shoppingEvent, StatusList.OPEN.name());
            if(CollectionUtils.isNotEmpty(openEventWorkItems)) {

                // check if the work items event created date is after the shopping event failure date or before it
                openEventWorkItems.forEach(eventWorkItem -> {
                    Event event = eventWorkItem.getEvent();
                    if(event.getEventDate().after(shoppingEvent.getEventDate()) || event.getEventDate().equals(shoppingEvent.getEventDate())) {
                        eventWorkItem.setStatus(StatusList.DELETED.name());
                        eventWorkItem.setLastUpdatedDate(new Date());
                        eventWorkItem.setDeleted(true);
                        eventWorkItem.setLastUpdatedBy(deletedBy);
                        eventWorkItemRepository.save(eventWorkItem);

                        event.setStatus(StatusList.DELETED.name());
                        event.setLastUpdatedDate(new Date());
                        event.setDeleted(true);
                        event.setLastUpdatedBy(deletedBy);
                        eventRepository.save(event);
                    } else {
                        eventWorkItem.setShoppingEvent(null);
                        eventWorkItemRepository.save(eventWorkItem);
                    }
                });
            }
        } catch(Exception ex) {
            ex.printStackTrace();
            throw new ApplicationException(ex.getMessage());
        }
    }

    public void deleteEvent(UUID eventUUID, String deletedBy) {
        Event event = eventRepository.findByUuid(eventUUID);
        if (Objects.nonNull(event)) {
            if (Objects.nonNull(event.getEventWorkItemId())) {
                List<EventWorkItem> eventWorkItems = eventWorkItemRepository
                        .findAllByEvent_UuidAndStatusNotAndDeletedNot(event.getUuid(), StatusList.InActive.name(), true);

                List<Long> eventWorkItemIds = new ArrayList<>();
                if (CollectionUtils.isNotEmpty(eventWorkItems)) {
                    eventWorkItems.forEach(workItem -> {
                        workItem.setStatus(StatusList.InActive.name());
                        workItem.setLastUpdatedDate(new Date());
                        workItem.setDeleted(true);
                        workItem.setLastUpdatedBy(deletedBy);
                        workItem.setShoppingEvent(null);
                        eventWorkItemRepository.save(workItem);

                        eventWorkItemIds.add(workItem.getEventWorkItemId());
                    });

                    //Get Event WorkItem Meta Tags and mark them as deleted
                    Set<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                            .findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(eventWorkItemIds, StatusList.Active.name(), false);
                    if (CollectionUtils.isNotEmpty(eventWorkItemMetaTags)) {
                        eventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {
                            eventWorkItemMetaTag.setStatus(StatusList.InActive.name());
                            eventWorkItemMetaTag.setLastUpdatedDate(new Date());
                            eventWorkItemMetaTag.setDeleted(true);
                            eventWorkItemMetaTag.setLastUpdatedBy(deletedBy);
                            eventWorkItemMetaTagsRepository.save(eventWorkItemMetaTag);
                        });
                    }

                    List<EventComments> eventCommentsList = eventCommentsRepository
                            .findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(eventWorkItemIds, StatusList.Active.name(), false);
                    if (CollectionUtils.isNotEmpty(eventCommentsList)) {
                        eventCommentsList.forEach(eventComment -> {
                            eventComment.setStatus(StatusList.InActive.name());
                            eventComment.setLastUpdatedDate(new Date());
                            eventComment.setDeleted(true);
                            eventComment.setLastUpdatedBy(deletedBy);
                            eventCommentsRepository.save(eventComment);
                        });
                    }
                }
            }
            event.setStatus(StatusList.InActive.name());
            event.setLastUpdatedDate(new Date());
            event.setDeleted(true);
            event.setLastUpdatedBy(deletedBy);
            eventRepository.save(event);
        }
    }

    private EventsImportFailedRecordsDto mapEventsImportDtotoEventsImportFailedRecords(List<EventImportDto> eventImportDto,Long totalrecordsCount){
        EventsImportFailedRecordsDto eventsImportFailedRecordsDto = new EventsImportFailedRecordsDto();
        eventsImportFailedRecordsDto.setEventImportDtoList(eventImportDto);
        eventsImportFailedRecordsDto.setFailedRecordsCount((long) eventImportDto.size());
        eventsImportFailedRecordsDto.setTotalRecordsCount(totalrecordsCount);
        return  eventsImportFailedRecordsDto;
    }

    private EventsImportRecordsDto mapToEventsImportRecords(List<EventImportStatusDto> records, AtomicInteger savedRecordsCount, AtomicInteger unsavedRecordsCount){
        EventsImportRecordsDto eventsImportRecordsDto = new EventsImportRecordsDto();
        eventsImportRecordsDto.setEventImportStatusDtoList(records);
        eventsImportRecordsDto.setFailedRecordsCount((long) unsavedRecordsCount.get());
        eventsImportRecordsDto.setTotalRecordsCount((long) (unsavedRecordsCount.get()+savedRecordsCount.get()));
        return  eventsImportRecordsDto;
    }

    public Page<EventUnitIdDto> getAllShoppingAndNonShoppingEvents(AssetEventsDto assetEventsDto, Pageable pageable, String[] statuses) {

        Set<AssetOwnerSummary> assetOwnerSummarySet = eventsSupport.assetLookUpV2_1(assetEventsDto.getSearchItem(),
                assetEventsDto.getFleetUuids(), true);
        Map<UUID, UnitInfoDto> unitInfoMap = eventsSupport.getUuidUnitInfoDtoMapFromAssetOwnerSummary(assetOwnerSummarySet);
        Set<UUID> assetUuids = unitInfoMap.keySet();
        Page<Event> pageableEvents = getAllShoppingAndNonShoppingEvents(assetEventsDto, pageable, assetUuids, statuses);
        Map<String, String> shopLocationNamesMap = new HashMap<>();
        eventsSupport.getAllShopLocations().forEach(shopLocationDto -> shopLocationNamesMap.put(
                shopLocationDto.getUuid(), shopLocationDto.getName()));
        return eventSupport.buildEventUnitIdDto(unitInfoMap, pageableEvents, shopLocationNamesMap);
    }

    private Page<Event> getAllShoppingAndNonShoppingEvents(AssetEventsDto assetEventsDto, Pageable pageable, Set<UUID> assetUuids, String[] statuses) {
        Page<Event> eventsPage = eventRepository.findAll(new Specification<Event>() {
            @Override
            public Predicate toPredicate(Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Search on eventTypeCodes
                if (CollectionUtils.isNotEmpty(assetEventsDto.getEventTypeCodes())) {
                    predicates.add(root.join("eventType").get("eventTypeCode")
                            .in(assetEventsDto.getEventTypeCodes()));
                }

                // Search on eventDate
                if (isNotEmpty(assetEventsDto.getEventStartDate()) &&
                        isNotEmpty(assetEventsDto.getEventEndDate())) {
                    predicates.add(criteriaBuilder.between(root.get("eventDate"),
                            assetEventsDto.getEventStartDate(), assetEventsDto.getEventEndDate()));
                }

                // Status filtering
                if (ObjectUtils.isNotEmpty(statuses)) {
                    predicates.add(root.get("status").in(statuses));
                } else {
                    // Avoiding InActive status
                    predicates.add(criteriaBuilder.notEqual(root.get("status"), StatusList.InActive.name()));
                }

                // Search on asset uuids
                predicates.add(root.get("assetUuid").in(assetUuids));

                // Search on event description
                if (StringUtils.isNotBlank(assetEventsDto.getEventDescriptionSearch())) {
                    predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("eventDescription")), "%"
                            + assetEventsDto.getEventDescriptionSearch().toUpperCase() + "%"));
                }

                // Search on deleted
                predicates.add(criteriaBuilder.isFalse(root.get("deleted")));

                Subquery<Long> subquery = query.subquery(Long.class);
                Root<EventWorkItem> ewRoot = subquery.from(EventWorkItem.class);
                Join<EventWorkItem, Event> eventJoin = ewRoot.join("event");
                Join<Event, EventType> eventTypeJoin = eventJoin.join("eventType");

                subquery.select(ewRoot.get("eventWorkItemId"))
                        .where(criteriaBuilder.equal(ewRoot.get("eventWorkItemId"), root.get("eventWorkItemId")),
                                criteriaBuilder.or(
                                        criteriaBuilder.equal(eventTypeJoin.get("eventTypeCode"), EVENT_TYPE_CODE_SHOPPING),
                                        criteriaBuilder.and(
                                                criteriaBuilder.notEqual(eventTypeJoin.get("eventTypeCode"), EVENT_TYPE_CODE_SHOPPING),
                                                criteriaBuilder.isNull(ewRoot.get("shoppingEvent"))
                                        )
                                ));

                predicates.add(criteriaBuilder.exists(subquery));

                return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
            }
        }, pageable);
        eventsPage.getTotalElements();        // get total elements
        eventsPage.getTotalPages();           // get total pages
        eventsPage.getContent();       // get List of events
        return eventsPage;
    }

    public List<EventWorkItemDto> getAllNonShoppingEventWorkItemsByShoppingEvent(Long eventWorkItemUid) {
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findNonShoppingEventWorkItemsByShoppingEvent(eventWorkItemUid);
        if (CollectionUtils.isEmpty(eventWorkItems)) {
            return Collections.emptyList();
        }
        return eventWorkItems.stream()
                .map(workItem -> {
                    EventWorkItemDto dto = eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(workItem);
                    dto.setEventWorkItemId(workItem.getEventWorkItemId());
                    return dto;
                })
                .toList();
    }

    private void cloneAndSaveComments(List<Long> oldIds, Map<Long, EventWorkItem> oldToNewWorkItemMap, String updatedBy, Date now) {
        List<EventComments> oldEventComments = eventCommentsRepository.findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(oldIds, StatusList.Active.name(), false);
        List<EventComments> clonedEventComments = oldEventComments.stream().map(oldComments -> {
            EventComments eventComments = new EventComments();
            eventComments.setEventWorkItem(oldToNewWorkItemMap.get(oldComments.getEventWorkItem().getEventWorkItemId()));
            eventComments.setCommentDate(oldComments.getCommentDate());
            eventComments.setCommentText(oldComments.getCommentText());
            eventComments.setCommentType(oldComments.getCommentType());
            eventComments.setStatus(StatusList.Active.name());
            eventComments.setDeleted(false);
            eventComments.setCreatedBy(updatedBy);
            eventComments.setLastUpdatedBy(updatedBy);
            eventComments.setCreatedDate(now);
            eventComments.setLastUpdatedDate(now);
            return eventComments;
        }).toList();
        eventCommentsRepository.saveAll(clonedEventComments);
    }

    private void cloneAndSaveParts(List<Long> oldIds, Map<Long, EventWorkItem> oldToNewWorkItemMap, String updatedBy, Date now) {
        List<EventParts> oldEventParts = eventPartsRepository.findByEventWorkItem_EventWorkItemIdInAndStatusEquals(oldIds, StatusList.Active.name());
        List<EventParts> clonedEventParts = oldEventParts.stream().map(oldPart -> {
            EventParts eventParts = new EventParts();
            eventParts.setEventWorkItem(oldToNewWorkItemMap.get(oldPart.getEventWorkItem().getEventWorkItemId()));
            eventParts.setPartNumber(oldPart.getPartNumber());
            eventParts.setPartDescription(oldPart.getPartDescription());
            eventParts.setSerialNumberOut(oldPart.getSerialNumberOut());
            eventParts.setSerialNumberIn(oldPart.getSerialNumberIn());
            eventParts.setPosition(oldPart.getPosition());
            eventParts.setQuantity(oldPart.getQuantity());
            eventParts.setMiscInfo(oldPart.getMiscInfo());
            eventParts.setMetaTagCodeUuid(oldPart.getMetaTagCodeUuid());
            eventParts.setStatus(StatusList.Active.name());
            eventParts.setDeleted(false);
            eventParts.setCreatedBy(updatedBy);
            eventParts.setLastUpdatedBy(updatedBy);
            eventParts.setCreatedDate(now);
            eventParts.setLastUpdatedDate(now);
            return eventParts;
        }).toList();
        eventPartsRepository.saveAll(clonedEventParts);
    }

    private void cloneAndSaveMetaTags(List<Long> oldIds, Map<Long, EventWorkItem> oldToNewWorkItemMap, String updatedBy, Date now) {
        Set<EventWorkItemMetaTags> oldEventWorkItemMetaTags = eventWorkItemMetaTagsRepository.findAllByEventWorkItem_EventWorkItemIdInAndStatusEqualsAndDeleted(oldIds, StatusList.Active.name(), false);
        List<EventWorkItemMetaTags> clonedEventWorkItemMetaTags = oldEventWorkItemMetaTags.stream().map(oldMetaTags -> {
            EventWorkItemMetaTags eventWorkItemMetaTags = new EventWorkItemMetaTags();
            eventWorkItemMetaTags.setEventWorkItem(oldToNewWorkItemMap.get(oldMetaTags.getEventWorkItem().getEventWorkItemId()));
            eventWorkItemMetaTags.setMetaDate(oldMetaTags.getMetaDate());
            eventWorkItemMetaTags.setMetaTagCodeUuid(oldMetaTags.getMetaTagCodeUuid());
            eventWorkItemMetaTags.setMetaTagText(oldMetaTags.getMetaTagText());
            eventWorkItemMetaTags.setStatus(StatusList.Active.name());
            eventWorkItemMetaTags.setDeleted(false);
            eventWorkItemMetaTags.setCreatedBy(updatedBy);
            eventWorkItemMetaTags.setLastUpdatedBy(updatedBy);
            eventWorkItemMetaTags.setCreatedDate(now);
            eventWorkItemMetaTags.setLastUpdatedDate(now);
            return eventWorkItemMetaTags;
        }).toList();
        eventWorkItemMetaTagsRepository.saveAll(clonedEventWorkItemMetaTags);
    }

    @Transactional
    public void rollStatus(UnitToShopLocationDto unitToShopLocationDto) {
        try {
            // Fetch existing shopping event with SHOPPED status
            Event oldShoppingEvent = eventRepository.findByUuidAndStatus(
                    eventSupport.getUuidFromString(unitToShopLocationDto.getEventDto().getUuid()),
                    StatusList.SHOPPED.name());

            String previousShoppingTypeCode = getPrimaryShoppingTypeCode(oldShoppingEvent);

            Date updatedDate = new Date();
            unitToShopLocationDto.setShoppedDateTime(updatedDate);
            String updatedBy = unitToShopLocationDto.getEventDto().getLastUpdatedBy();
            List<EventWorkItem> oldWorkItems = new ArrayList<>();
            Map<Long, EventWorkItem> oldToNewWorkItemMap = new HashMap<>();

            // Shopping types
            List<ShoppingType> shoppingTypes = unitToShopLocationDto.getShoppingTypeList().stream().map(
                    shoppingTypeDto -> shoppingTypeRepository.findByUuid(eventSupport.getUuidFromString(
                            shoppingTypeDto.getUuid()))).collect(Collectors.toList());

            ShoppingType primaryShoppingType = shoppingTypes.stream().filter(ShoppingType::getIsPrimary).findFirst().get();

            String rolledStatusString = String.format(SHOPPING_ROLL_DESCRIPTION_TEMPLATE, previousShoppingTypeCode,
                    primaryShoppingType.getShoppingTypeCode());

            Event shoppedEvent = cloneEvent(oldShoppingEvent, updatedDate, updatedBy);
            // Create EventWorkItem
            shoppedEvent.setReferenceId(primaryShoppingType.getUuid());

            // Clone new shopping event
            Event newShoppingEvent = eventRepository.save(shoppedEvent);

            // Close oldShoppingEvent
            oldShoppingEvent.setEventCloseDate(updatedDate);
            oldShoppingEvent.setLastUpdatedDate(updatedDate);
            oldShoppingEvent.setLastUpdatedBy(updatedBy);
            oldShoppingEvent.setStatus(StatusList.CLOSED.name());
            eventRepository.save(oldShoppingEvent);

            // Clone or create new shopping work item
            Optional<EventWorkItem> optionalEventWorkItem = eventWorkItemRepository.findById(oldShoppingEvent.getEventWorkItemId());
            if (optionalEventWorkItem.isPresent()) {
                EventWorkItem oldShoppingWorkItem = optionalEventWorkItem.get();
                EventWorkItem newShoppingWorkItem = eventWorkItemRepository.save(cloneEventWorkItem(oldShoppingWorkItem, updatedDate, updatedBy, newShoppingEvent, newShoppingEvent));

                newShoppingEvent.setEventWorkItemId(newShoppingWorkItem.getEventWorkItemId());
                eventRepository.save(newShoppingEvent);
                mapUnitToShopLocationDto(unitToShopLocationDto, newShoppingEvent, updatedDate, newShoppingWorkItem);

                // Create EventWorkItem For Turnover comments
                EventWorkItem turnoverEventWorkItem = createEventWorkItemForShopping(
                        unitToShopLocationDto, newShoppingEvent, WORK_ITEM_TYPE_CODE_ST, TURN_OVER_COMMENT);
                turnoverEventWorkItem.setCloseoutDescription(TURN_OVER_COMMENT);
                turnoverEventWorkItem.setCloseoutDate(updatedDate);
                turnoverEventWorkItem.setStatus(StatusList.CLOSED.name());

                eventWorkItemRepository.save(turnoverEventWorkItem);

                oldShoppingWorkItem.setCloseoutDate(updatedDate);
                oldShoppingWorkItem.setStatus(StatusList.CLOSED.name());
                oldShoppingWorkItem.setCloseoutDescription(rolledStatusString);
                oldShoppingWorkItem.setCreatedBy(updatedBy);
                oldShoppingWorkItem.setCreatedDate(updatedDate);
                oldShoppingWorkItem.setLastUpdatedBy(updatedBy);
                oldShoppingWorkItem.setLastUpdatedDate(updatedDate);
                oldShoppingWorkItem.setDuplicateEventWorkItemId(null);

                eventWorkItemRepository.save(oldShoppingWorkItem);

                oldToNewWorkItemMap.put(oldShoppingWorkItem.getEventWorkItemId(), newShoppingWorkItem);
                oldWorkItems.add(oldShoppingWorkItem);
            }

            List<EventWorkItem> shoppingWorkItems = eventWorkItemRepository.findByShoppingEventUuidAndStatusIsNotAndDeletedOrderByEventDate(oldShoppingEvent.getUuid(),
                    StatusList.InActive.name(), false);
            Set<EventWorkItem> turnOverAndRelApproval = shoppingWorkItems.stream().filter(workItem ->
                    StringUtils.equalsAnyIgnoreCase(workItem.getWorkItemDescription(), new String[]{TURN_OVER_COMMENT, RELEASE_APPROVAL})).collect(Collectors.toSet());
            shoppingWorkItems.removeAll(turnOverAndRelApproval);
            oldWorkItems.addAll(shoppingWorkItems);

            // Close old turn over and release approval
            turnOverAndRelApproval.forEach(workItem -> {
                if(!StringUtils.equalsIgnoreCase(workItem.getStatus(), StatusList.CLOSED.name())) {
                    workItem.setCloseoutDate(updatedDate);
                    workItem.setStatus(StatusList.CLOSED.name());
                    workItem.setDuplicateEventWorkItemId(null);
                    workItem.setCloseoutDescription(rolledStatusString);
                    workItem.setCreatedBy(updatedBy);
                    workItem.setCreatedDate(updatedDate);
                    workItem.setLastUpdatedBy(updatedBy);
                    workItem.setLastUpdatedDate(updatedDate);

                    eventWorkItemRepository.save(workItem);
                }
            });

        /*List<EventWorkItem> openAndDeferredWorkItems = shoppingWorkItems.stream().filter(eventWorkItem ->
                StringUtils.equalsAnyIgnoreCase(StatusList.OPEN.name(), StatusList.DEFERRED.name())).toList();

        shoppingWorkItems.removeAll(openAndDeferredWorkItems);

        // Now shopping work items have only closed work items*/
            shoppingWorkItems.forEach(workItem -> {
                Event event = workItem.getEvent();
                EventWorkItem newEventWorkItem = eventWorkItemRepository.save(cloneEventWorkItem(workItem, updatedDate, updatedBy, newShoppingEvent, event));
                if (StringUtils.equalsAnyIgnoreCase(workItem.getStatus(), new String[]{StatusList.OPEN.name(), StatusList.DEFERRED.name()})) {
                    workItem.setCloseoutDate(updatedDate);
                    workItem.setStatus(StatusList.CLOSED.name());
                    workItem.setDuplicateEventWorkItemId(null);
                    workItem.setCloseoutDescription(rolledStatusString);
                    workItem.setCreatedBy(updatedBy);
                    workItem.setCreatedDate(updatedDate);
                    workItem.setLastUpdatedBy(updatedBy);
                    workItem.setLastUpdatedDate(updatedDate);

                    eventWorkItemRepository.save(workItem);
                }
                // Update event, check if the primary work item's event is same as this or not
                if (event.getEventWorkItemId().equals(workItem.getEventWorkItemId())) {
                    event.setEventWorkItemId(newEventWorkItem.getEventWorkItemId());
                    event.setLastUpdatedDate(updatedDate);
                    event.setLastUpdatedBy(updatedBy);

                    eventRepository.save(event);
                }
                oldToNewWorkItemMap.put(workItem.getEventWorkItemId(), newEventWorkItem);
            });

            List<Long> oldWorkItemIds = oldWorkItems.stream().map(EventWorkItem::getEventWorkItemId).collect(Collectors.toList());

            // Clone related entities
            cloneAndSaveComments(oldWorkItemIds, oldToNewWorkItemMap, updatedBy, updatedDate);
            cloneAndSaveParts(oldWorkItemIds, oldToNewWorkItemMap, updatedBy, updatedDate);
            cloneAndSaveMetaTags(oldWorkItemIds, oldToNewWorkItemMap, updatedBy, updatedDate);

            EventWorkItemDto eventWorkItemDto = EventWorkItemDto.builder().createdBy(updatedBy).lastUpdatedBy(updatedBy)
                    .workItemDate(updatedDate).workItemDescription(newShoppingEvent.getEventDescription()).isDeleted(false).build();
            unitToShopLocationDto.getEventDto().setEventWorkItem(eventWorkItemDto);

            // Mods
            List<Event> events = fetchShoppedOrOpenEventsByAsset(unitToShopLocationDto.getEventDto().getAssetUuid());
            events.removeAll(List.of(oldShoppingEvent, newShoppingEvent));
            // Get OpenWorkItemsToAssociateToShopping
            List<EventWorkItem> workItemList =
                    getOpenWorkItemsToAssociateToShopping(unitToShopLocationDto.getShoppedDateTime(), events);
            List<EventWorkItem> openWorkItemsToAssociateToShopping = workItemList.stream().filter(
                    eventWorkItem -> Objects.isNull(eventWorkItem.getShoppingEvent()) || (!eventWorkItem
                            .getShoppingEvent().equals(oldShoppingEvent))|| (!eventWorkItem
                            .getShoppingEvent().equals(newShoppingEvent))).collect(Collectors.toList());

            if (CollectionUtils.isNotEmpty(openWorkItemsToAssociateToShopping)) {
                // Fetching the work items of type "MD", "SI", "PC", "FT" instead of only "MD" and filtering them
                List<EventWorkItem> modificationEventWorkItems = openWorkItemsToAssociateToShopping.stream()
                        .filter(eventWorkItem -> StringUtils.equalsAny(eventWorkItem.getWorkItemType()
                                .getWorkItemCode(), WORK_ITEM_CODES_MODS)).collect(Collectors.toList());
                if (CollectionUtils.isNotEmpty(modificationEventWorkItems)) {
                    filteringWorkItemsByShoppingType(openWorkItemsToAssociateToShopping,
                            modificationEventWorkItems, shoppingTypes);
                }
                openWorkItemsToAssociateToShopping.forEach(openEventWorkItem -> {
                    // Update shopped details
                    openEventWorkItem.setShoppingEvent(newShoppingEvent);
                    openEventWorkItem.setWorkItemDate(unitToShopLocationDto.getShoppedDateTime());
                    openEventWorkItem.setCreatedDate(newShoppingEvent.getEventDate());
                    openEventWorkItem.setLastUpdatedDate(newShoppingEvent.getEventDate());
                    openEventWorkItem.setCreatedBy(newShoppingEvent.getCreatedBy());
                    openEventWorkItem.setLastUpdatedBy(newShoppingEvent.getCreatedBy());

                    eventWorkItemRepository.save(openEventWorkItem);
                });
            }

            // Standard Tasks and scheduled Logic
            shoppingTypes.forEach(shoppingType -> {
                // Standard Tasks
                List<ShoppingTypeWorkItem> shoppingTypeWorkItemsList = getStandardTasks(shoppingType
                        , unitToShopLocationDto.getEventDto().getAssetUuid());
                // Filter with reference ids
                List<UUID> referenceUuids = oldWorkItems.stream().map(EventWorkItem::getReferenceId).collect(Collectors.toList());
                List<ShoppingTypeWorkItem> filteredList = shoppingTypeWorkItemsList.stream().filter(
                        obj -> !referenceUuids.contains(obj.getUuid())).collect(Collectors.toList());

                if (CollectionUtils.isNotEmpty(filteredList)) {
                    // Add Standard tasks
                    filteredList.forEach(shoppingTypeWorkItem -> {
                        addStandardTasks(unitToShopLocationDto, shoppingTypeWorkItem, newShoppingEvent);
                    });
                }

                // Scheduled and UnScheduled
                createScheduledOrUnscheduledEvents(unitToShopLocationDto, shoppingType, newShoppingEvent,
                    newShoppingEvent, new ArrayList<>(), openWorkItemsToAssociateToShopping);
            });

        }catch(Exception ex) {
            ex.printStackTrace();
            throw new ApplicationException(ERROR_UPDATING_ROLLING_STATUS);
        }
    }

    private String getPrimaryShoppingTypeCode(Event shoppingEvent)  {
        if(Objects.nonNull(shoppingEvent.getReferenceId())){
            ShoppingType shoppingType = shoppingTypeRepository.findByUuid(shoppingEvent.getReferenceId());
            if(Objects.nonNull(shoppingType) && shoppingType.getIsPrimary()) {
                return shoppingType.getShoppingTypeCode();
            }
        }
        Set<UUID> shoppingTypeUuidSet = new HashSet<>();
        shoppingTypeUuidSet.add(shoppingEvent.getReferenceId());
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEvent(shoppingEvent);
        if(CollectionUtils.isNotEmpty(eventWorkItems)) {
            Set<UUID> shoppingTypeUuids = eventWorkItems.stream().map(eventWorkItem -> eventWorkItem
                    .getEvent().getReferenceId()).collect(Collectors.toSet());
            shoppingTypeUuidSet.addAll(shoppingTypeUuids);
        }
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findAllByUuidIn(shoppingTypeUuidSet);
        Set<ShoppingType> primaryShoppingTypes = shoppingTypes.stream().filter(ShoppingType::getIsPrimary).collect(Collectors.toSet());
        // Added filter to remove other primary shopping types
        primaryShoppingTypes.removeIf(shoppingType -> shoppingType.getIsPrimary() && Objects.nonNull(
                shoppingEvent.getReferenceId()) && !shoppingEvent.getReferenceId().equals(shoppingType.getUuid())
        );

        return Optional.of(primaryShoppingTypes)
                .filter(CollectionUtils::isNotEmpty)
                .flatMap(list -> list.stream().findFirst())
                .map(ShoppingType::getShoppingTypeCode)
                .orElse(NOT_APPLICABLE);
    }

    private void mapUnitToShopLocationDto(UnitToShopLocationDto unitToShopLocationDto, Event newShoppingEvent, Date updatedDate, EventWorkItem newShoppingWorkItem) {
        unitToShopLocationDto.setEventDto(eventSupport.mapEventToEventDto(newShoppingEvent));
        unitToShopLocationDto.getEventDto().setEventWorkItem(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(newShoppingWorkItem));
        unitToShopLocationDto.setShoppingDescription(newShoppingEvent.getEventDescription());
        unitToShopLocationDto.setShoppedDateTime(updatedDate);
    }

    private Event cloneEvent(Event oldEvent, Date updatedDate, String updatedBy) {
        Event newEvent = new Event();
        newEvent.setAssetUuid(oldEvent.getAssetUuid());
        newEvent.setEventDate(updatedDate);
        newEvent.setEventDescription(oldEvent.getEventDescription());
        newEvent.setEventLocation(oldEvent.getEventLocation());
        newEvent.setEventWorkItemId(null);
        newEvent.setStatus(oldEvent.getStatus());
        newEvent.setCreatedBy(updatedBy);
        newEvent.setLastUpdatedBy(updatedBy);
        newEvent.setCreatedDate(updatedDate);
        newEvent.setLastUpdatedDate(updatedDate);
        newEvent.setDeleted(false);
        newEvent.setEventType(oldEvent.getEventType());
        newEvent.setXRefHistoryId(oldEvent.getXRefHistoryId());
        newEvent.setXRefShoppingId(oldEvent.getXRefShoppingId());
        return newEvent;
    }

    private EventWorkItem cloneEventWorkItem(EventWorkItem oldWorkItem, Date updatedDate, String updatedBy, Event newShoppingEvent, Event event) {

            EventWorkItem newItem = new EventWorkItem();
            newItem.setWorkItemType(oldWorkItem.getWorkItemType());
            newItem.setEvent(event);
            newItem.setShoppingEvent(newShoppingEvent);
            newItem.setDuplicateEventWorkItemId(null);
            newItem.setWorkItemDescription(oldWorkItem.getWorkItemDescription());
            newItem.setWorkItemDate(updatedDate);
            newItem.setWorkItemMetricUuid(oldWorkItem.getWorkItemMetricUuid());

            if (StatusList.CLOSED.name().equalsIgnoreCase(oldWorkItem.getStatus()) || (StatusList.DEFERRED.name().equalsIgnoreCase(oldWorkItem.getStatus()) && Objects.nonNull(oldWorkItem.getCloseoutDate()))) {
                newItem.setCloseoutDescription(oldWorkItem.getCloseoutDescription());
                newItem.setCloseoutDate(oldWorkItem.getCloseoutDate());
                newItem.setCloseoutLocationUuid(oldWorkItem.getCloseoutLocationUuid());
                newItem.setCloseoutLocationOther(oldWorkItem.getCloseoutLocationOther());
                newItem.setClosedBy(oldWorkItem.getClosedBy());
            }
            if (StringUtils.equalsAnyIgnoreCase(newItem.getWorkItemType().getWorkItemCode(), WORK_ITEM_CODE_SH)) {
                newItem.setCloseoutLocationUuid(oldWorkItem.getCloseoutLocationUuid());
                newItem.setCloseoutLocationOther(oldWorkItem.getCloseoutLocationOther());
            }
            newItem.setStatus(oldWorkItem.getStatus());
            newItem.setDeleted(false);
            newItem.setCreatedBy(updatedBy);
            newItem.setLastUpdatedBy(updatedBy);
            newItem.setCreatedDate(updatedDate);
            newItem.setLastUpdatedDate(updatedDate);

            return newItem;
        }
    public Page<EventHistoryDto> getEventHistory(AssetEventsDto assetEventsDto, String[] statuses, Pageable pageable, boolean isDescending) {
        try {
            // Resolve assets
            Set<AssetOwnerSummary> assetOwnerSummaries = eventsSupport.assetLookUpV2_1(
                    assetEventsDto.getSearchItem(),
                    assetEventsDto.getFleetUuids(),
                    true);

            Map<UUID, UnitInfoDto> unitInfoMap =
                    eventsSupport.getUuidUnitInfoDtoMapFromAssetOwnerSummary(assetOwnerSummaries);
            Set<UUID> assetUuids = unitInfoMap.keySet();

            // Get all events
            List<Event> events = getAllEventsList(assetEventsDto, assetUuids, statuses);

            if (events.isEmpty()) {
                return Page.empty();
            }

            // Get closed EventWorkItems
            List<Event> closedEvents = events.stream()
                    .filter(event -> event.getEventCloseDate() != null)
                    .collect(Collectors.toList());

            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(
                    closedEvents.stream()
                            .map(Event::getEventWorkItemId)
                            .collect(Collectors.toSet()));

            Map<Long, EventWorkItem> eventWorkItemMap = eventWorkItems.stream()
                    .collect(Collectors.toMap(
                            EventWorkItem::getEventWorkItemId,
                            Function.identity()));

            // Get EventTypeParameters
            List<EventTypeParameters> activeEventTypeParameters = eventTypeParametersRepository
                    .findAllByStatusAndDeletedAndEventTypeParameter(
                            StatusList.Active.name(), false, BACKGROUND_COLOR);

            Map<UUID, EventTypeParameters> eventTypeParameterMap = activeEventTypeParameters.stream()
                    .collect(Collectors.toMap(
                            eventTypeParam -> eventTypeParam.getEventType().getUuid(),
                            eventTypeParam -> eventTypeParam,
                            (existing, duplicate) -> existing));

            // Separate shopping & non-shopping events
            List<Event> shoppingEvents = events.stream()
                    .filter(e -> EVENT_TYPE_CODE_SHOPPING.equalsIgnoreCase(e.getEventType().getEventTypeCode()))
                    .collect(Collectors.toList());

            List<Event> nonShoppingEvents = events.stream()
                    .filter(e -> !EVENT_TYPE_CODE_SHOPPING.equalsIgnoreCase(e.getEventType().getEventTypeCode()))
                    .collect(Collectors.toList());

            Comparator<Event> eventDateComparator = Comparator.comparing(Event::getEventDate);
            if (isDescending) {
                eventDateComparator = eventDateComparator.reversed();
            }

            shoppingEvents.sort(eventDateComparator);
            nonShoppingEvents.sort(eventDateComparator);

            // startDate -> List of items
            Map<Date, List<EventHistoryDto>> timelineBlocks = new HashMap<>();
            Set<UUID> eventsUsedAsChildren = new HashSet<>();

            // Build shopping blocks
            for (Event shoppingEvent : shoppingEvents) {
                List<EventHistoryDto> blockItems = new ArrayList<>();

                // Add main shopping event
                blockItems.add(eventSupport.buildEventHistory(shoppingEvent, unitInfoMap, eventTypeParameterMap, false));

                // Find non-shopping children in window
                Date shoppingStart = shoppingEvent.getEventDate();
                Date shoppingEnd = Optional.ofNullable(shoppingEvent.getEventCloseDate()).orElse(new Date());

                List<EventHistoryDto> childEvents = nonShoppingEvents.stream()
                        .filter(other -> {
                            Date otherDate = other.getEventDate();
                            return otherDate != null &&
                                    !otherDate.before(shoppingStart) &&
                                    !otherDate.after(shoppingEnd) &&
                                    !eventsUsedAsChildren.contains(other.getUuid());
                        })
                        .sorted(eventDateComparator)
                        .map(child -> {
                            eventsUsedAsChildren.add(child.getUuid());
                            return eventSupport.buildEventHistory(child, unitInfoMap, eventTypeParameterMap, false);
                        })
                        .collect(Collectors.toList());

                blockItems.addAll(childEvents);

                // Add virtual release event
                if (shoppingEvent.getEventCloseDate() != null) {
                    EventHistoryDto releaseEvent = eventSupport.buildEventHistory(shoppingEvent, unitInfoMap, eventTypeParameterMap, true);

                    EventWorkItem eventWorkItem = eventWorkItemMap.get(releaseEvent.getEventWorkItemId());
                    releaseEvent.setEventDate(
                            ObjectUtils.isNotEmpty(eventWorkItem) ? eventWorkItem.getCloseoutDate() : null);
                    releaseEvent.setEventDescription(
                            ((ObjectUtils.isNotEmpty(eventWorkItem) && ObjectUtils.isNotEmpty(eventWorkItem
                                    .getCloseoutDescription())) ? eventWorkItem.getCloseoutDescription() : "")
                                    + "$#$" + (ObjectUtils.isNotEmpty(shoppingEvent.getEventDescription()) ?
                                    shoppingEvent.getEventDescription() : ""));
                    blockItems.add(releaseEvent);
                }

                // Put in map
                timelineBlocks.put(shoppingStart, blockItems);
            }

            // non-shopping events as own blocks
            nonShoppingEvents.stream()
                    .filter(event -> !eventsUsedAsChildren.contains(event.getUuid()))
                    .forEach(event -> {
                        timelineBlocks.put(event.getEventDate(),
                                List.of(eventSupport.buildEventHistory(event, unitInfoMap, eventTypeParameterMap, false)));
                    });

            // Sort map keys (start dates)
            List<Date> sortedKeys = new ArrayList<>(timelineBlocks.keySet());
            sortedKeys.sort((d1, d2) -> isDescending ? -d1.compareTo(d2) : d1.compareTo(d2));

            // Flatten to final structured list
            List<EventHistoryDto> finalStructuredEvents = new ArrayList<>();
            for (Date key : sortedKeys) {
                finalStructuredEvents.addAll(timelineBlocks.get(key));
            }

            // Paginate only real events
            List<EventHistoryDto> pagedResult = new ArrayList<>();
            int actualEventsCount = 0;
            int pageStartIndex = (int) pageable.getOffset();
            int pageEndIndex = pageStartIndex + pageable.getPageSize();

            for (EventHistoryDto dto : finalStructuredEvents) {
                boolean isVirtual = Boolean.TRUE.equals(dto.getReleaseEvent());
                if (actualEventsCount >= pageStartIndex && actualEventsCount < pageEndIndex) {
                    pagedResult.add(dto);
                }
                if (!isVirtual) {
                    actualEventsCount++;
                }
                if (actualEventsCount >= pageEndIndex) {
                    break;
                }
            }

            long totalRealEvents = finalStructuredEvents.stream()
                    .filter(e -> !Boolean.TRUE.equals(e.getReleaseEvent()))
                    .count();

            return new PageImpl<>(pagedResult, pageable, totalRealEvents);
        } catch (Exception exception) {
            throw new ApplicationException(FAILED_TO_FETCH_EVENT_HISTORY_DETAILS);
        }
    }

    public Page<EventHistoryDto> getEventHistoryNew(AssetEventsDto assetEventsDto, String[] statuses, Pageable pageable, boolean isDescending) {
        try {
            // Resolve assets
            Set<AssetOwnerSummary> assetOwnerSummaries = eventsSupport.assetLookUpV2_1(
                    assetEventsDto.getSearchItem(),
                    assetEventsDto.getFleetUuids(),
                    true);

            Map<UUID, UnitInfoDto> unitInfoMap =
                    eventsSupport.getUuidUnitInfoDtoMapFromAssetOwnerSummary(assetOwnerSummaries);
            Set<UUID> assetUuids = unitInfoMap.keySet();

            // Get all events
            List<Event> events = getAllEventsList(assetEventsDto, assetUuids, statuses);

            if (events.isEmpty()) {
                return Page.empty();
            }

            // Get closed EventWorkItems
            List<Event> closedEvents = events.stream()
                    .filter(event -> event.getEventCloseDate() != null)
                    .collect(Collectors.toList());

            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(
                    closedEvents.stream()
                            .map(Event::getEventWorkItemId)
                            .collect(Collectors.toSet()));

            Map<Long, EventWorkItem> eventWorkItemMap = eventWorkItems.stream()
                    .collect(Collectors.toMap(
                            EventWorkItem::getEventWorkItemId,
                            Function.identity()));

            // Get EventTypeParameters
            List<EventTypeParameters> activeEventTypeParameters = eventTypeParametersRepository
                    .findAllByStatusAndDeletedAndEventTypeParameter(
                            StatusList.Active.name(), false, BACKGROUND_COLOR);

            Map<UUID, EventTypeParameters> eventTypeParameterMap = activeEventTypeParameters.stream()
                    .collect(Collectors.toMap(
                            eventTypeParam -> eventTypeParam.getEventType().getUuid(),
                            eventTypeParam -> eventTypeParam,
                            (existing, duplicate) -> existing));

            // Build all EventHistoryDto
            List<EventHistoryDto> finalStructuredEvents = new ArrayList<>();

            // Build shopping blocks
            for (Event event : events) {
                // Add main event
                EventWorkItem eventWorkItem = eventWorkItemMap.get(event.getEventWorkItemId());
                EventHistoryDto eventHistoryDto = eventSupport.buildEventHistory(event, unitInfoMap, eventTypeParameterMap, false);
                if (ObjectUtils.isNotEmpty(event.getEventCloseDate())) {
                    eventHistoryDto.setEventDescription(
                            ((ObjectUtils.isNotEmpty(eventWorkItem) && ObjectUtils.isNotEmpty(eventWorkItem
                                    .getCloseoutDescription())) ? eventWorkItem.getCloseoutDescription() : "")
                                    + "$#$" + (ObjectUtils.isNotEmpty(event.getEventDescription()) ?
                                    event.getEventDescription() : ""));
                }
                finalStructuredEvents.add(eventHistoryDto);

                // Add virtual release event
                if (EVENT_TYPE_CODE_SHOPPING.equalsIgnoreCase(event.getEventType().getEventTypeCode())
                        && event.getEventCloseDate() != null) {
                    EventHistoryDto releaseEvent = eventSupport.buildEventHistory(event, unitInfoMap, eventTypeParameterMap, true);

                    releaseEvent.setEventDate(
                            ObjectUtils.isNotEmpty(eventWorkItem) ? eventWorkItem.getCloseoutDate() : null);
                    releaseEvent.setEventDescription(
                            ((ObjectUtils.isNotEmpty(eventWorkItem) && ObjectUtils.isNotEmpty(eventWorkItem
                                    .getCloseoutDescription())) ? eventWorkItem.getCloseoutDescription() : "")
                                    + "$#$" + (ObjectUtils.isNotEmpty(event.getEventDescription()) ?
                                    event.getEventDescription() : ""));
                    finalStructuredEvents.add(releaseEvent);
                }
            }

            // Sort by eventDate
            Comparator<EventHistoryDto> comparator = Comparator.comparing(EventHistoryDto::getEventDate,
                    Comparator.nullsLast(Date::compareTo));
            if (isDescending) {
                comparator = comparator.reversed();
            }
            finalStructuredEvents.sort(comparator);

            // Paginate only real events
            List<EventHistoryDto> pagedResult = new ArrayList<>();
            int actualEventsCount = 0;
            int pageStartIndex = (int) pageable.getOffset();
            int pageEndIndex = pageStartIndex + pageable.getPageSize();

            for (EventHistoryDto dto : finalStructuredEvents) {
                boolean isVirtual = Boolean.TRUE.equals(dto.getReleaseEvent());
                if (actualEventsCount >= pageStartIndex && actualEventsCount < pageEndIndex) {
                    pagedResult.add(dto);
                }
                if (!isVirtual) {
                    actualEventsCount++;
                }
                if (actualEventsCount >= pageEndIndex) {
                    break;
                }
            }

            long totalRealEvents = finalStructuredEvents.stream()
                    .filter(e -> !Boolean.TRUE.equals(e.getReleaseEvent()))
                    .count();

            return new PageImpl<>(pagedResult, pageable, totalRealEvents);
        } catch (Exception exception) {
            throw new ApplicationException(FAILED_TO_FETCH_EVENT_HISTORY_DETAILS);
        }
    }

    private List<Event> getAllEventsList(AssetEventsDto assetEventsDto, Set<UUID> assetUuids, String[] statuses) {
        return eventRepository.findAll(new Specification<Event>() {
            @Override
            public Predicate toPredicate(Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Filter by eventTypeCodes
                if (CollectionUtils.isNotEmpty(assetEventsDto.getEventTypeCodes())) {
                    predicates.add(criteriaBuilder.and(
                            root.join("eventType").get("eventTypeCode").in(assetEventsDto.getEventTypeCodes())
                    ));
                }

                // Filter by eventDate range
                if (ObjectUtils.isNotEmpty(assetEventsDto.getEventStartDate()) &&
                        ObjectUtils.isNotEmpty(assetEventsDto.getEventEndDate())) {
                    predicates.add(criteriaBuilder.between(
                            root.get("eventDate"),
                            assetEventsDto.getEventStartDate(),
                            assetEventsDto.getEventEndDate()
                    ));
                }

                // Filter by eventClose range
                if (ObjectUtils.isNotEmpty(assetEventsDto.getEventCloseStartDate()) &&
                        ObjectUtils.isNotEmpty(assetEventsDto.getEventCloseEndDate())) {
                    predicates.add(criteriaBuilder.between(
                            root.get("eventCloseDate"),
                            assetEventsDto.getEventCloseStartDate(),
                            assetEventsDto.getEventCloseEndDate()
                    ));
                }

                // Filter by statuses
                if (ObjectUtils.isNotEmpty(statuses)) {
                    predicates.add(root.get("status").in(statuses));
                } else {
                    predicates.add(criteriaBuilder.notEqual(
                            root.get("status"),
                            StatusList.InActive.name()
                    ));
                }

                // Filter by assetUuids
                predicates.add(root.get("assetUuid").in(assetUuids));

                // Filter by event description (if search text provided)
                if (StringUtils.isNotBlank(assetEventsDto.getEventDescriptionSearch())) {
                    predicates.add(criteriaBuilder.like(
                            criteriaBuilder.upper(root.get("eventDescription")),
                            "%" + assetEventsDto.getEventDescriptionSearch().toUpperCase() + "%"
                    ));
                }

                // Exclude deleted events
                predicates.add(criteriaBuilder.isFalse(root.get("deleted")));

                return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
            }
        });
    }


    public boolean isEligibleForRollStatus(UUID eventUuid) {
        try {
            Event shoppingEvent = eventRepository.findByUuid(eventUuid);
            List<Event> alreadyRolledEvents = eventRepository.findByAssetUuidAndEventCloseDateAndEventType_EventTypeCode(
                    shoppingEvent.getAssetUuid(),
                    shoppingEvent.getEventDate(),
                    EVENT_TYPE_CODE_SHOPPING);
            return CollectionUtils.isNotEmpty(alreadyRolledEvents) ? Boolean.FALSE : Boolean.TRUE;
        } catch (Exception e) {
            throw new ApplicationException(ROLL_STATUS_ELIGIBILITY_CHECK_FAILED);
        }
    }
    public static void validateDateRange(Date failureDate,boolean failureDateFlag){

        // Current UTC time
        Date now = new Date();
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        // Lower bound (10 years ago UTC)
        cal.setTime(now);
        cal.add(Calendar.YEAR, -10);
        Date lowerBound = cal.getTime();
        // Upper bound (10 years ahead UTC)
        cal.setTime(now);
        cal.add(Calendar.YEAR, 10);
        Date upperBound = cal.getTime();
         if(failureDateFlag) {
             if (failureDate.before(lowerBound) || failureDate.after(upperBound)) {
                 throw new ValidationException(INVALID_FAILURE_DATE);
             }
         }
         else{
             if (failureDate.before(lowerBound) || failureDate.after(upperBound)) {
                 throw new ValidationException(INVALID_RELEASE_DATE);
             }
         }

    }
   private static void validateReleaseDate(EventImportDto eventImportDto){
           Calendar calendar = Calendar.getInstance();
           calendar.setTime(eventImportDto.getReleaseDateTime());
           int year = calendar.get(Calendar.YEAR);

           if (year == 1970) {
               throw new ValidationException(MISFORMATTED_RELEASE_DATE);
           }
    }
}
