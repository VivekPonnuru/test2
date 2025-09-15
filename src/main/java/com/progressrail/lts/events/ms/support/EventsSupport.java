package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.alerts.common.dto.AlertSendEmailRequestDto;
import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.config.BearerTokenWrapper;
import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.ModificationType;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.ModificationTypeRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.crud.service.exception.ServiceNotReachableException;
import com.progressrail.lts.events.ms.openfeignclients.AlertServiceClient;
import com.progressrail.lts.events.ms.openfeignclients.MasterServiceClient;
import com.progressrail.lts.masterdata.common.dto.*;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Component
public class EventsSupport {
    @Autowired
    private AlertServiceClient alertServiceClient;

    @Autowired
    private MasterServiceClient masterServiceClient;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private ModificationTypeRepository modificationTypeRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private BearerTokenWrapper tokenWrapper;

    public List<UUID> getMetaTagCodeUuid(String metaTagCodeDescription) {

        // MetaTagCodeService
        ResponseEntity<List<MetaTagCodeDto>> responseEntity = masterServiceClient.getByDescription(metaTagCodeDescription, getBearerToken());

        if (responseEntity.getStatusCodeValue() == HttpStatus.OK.value()) {
            // MetaTagCodeDto
            if (CollectionUtils.isNotEmpty(responseEntity.getBody())) {

                List<UUID> uuidList = responseEntity.getBody().stream().map(metaTagCodeDto -> UUID.fromString(metaTagCodeDto.getUuid()))
                        .collect(Collectors.toList());

                return uuidList;
            }
        } else {
            throw new ServiceNotReachableException(MASTER_DATA_SERVICE_NOT_AVAILABLE);
        }

        return Collections.emptyList();
    }

    public Set<AssetOwnerDto> fetchAssetOwnerDtosBySearchItemAndUserId(String userId, String searchItem) {
        Set<AssetOwnerDto> body = masterServiceClient.fetchAssetOwnersBySearchItemForEventList(userId, searchItem, getBearerToken());
        return body;
    }

    public Set<AssetOwnerDto> fetchAssetOwnersBySearchItem(AssetEventsDto assetEventsDto) {
        Set<AssetOwnerDto> body = masterServiceClient.fetchAssetOwnersBySearchItem(assetEventsDto, getBearerToken());
        return body;
    }

    public Set<AssetOwnerDto> fetchAssetOwnerByFleetDescriptionAndUserId(String userId, String searchItem) {
        Set<AssetOwnerDto> body =masterServiceClient.fetchAssetOwnersByFleetDescription(userId, searchItem, getBearerToken());
        return body;
    }

    public UUID fetchAssetUuidByUnitId(String unitId) {
        UUID body = masterServiceClient.getAssetUuidByUnitId(unitId, getBearerToken());
        return body;
    }

    /**
     * Get ShopLocationDetails
     *
     * @param shopLocationUuid ShopLocationUuid
     * @return ShopLocationDto
     */
    public ShopLocationDto getShopLocationDetails(String shopLocationUuid) {
        // ShopLocationService
        ResponseEntity<ShopLocationDto> responseEntity = masterServiceClient.getByUuid(shopLocationUuid, getBearerToken());

        if (responseEntity.getStatusCodeValue() == HttpStatus.OK.value()) {
            // ShopLocationDto
            if (Objects.nonNull(responseEntity.getBody())) {
                return responseEntity.getBody();
            }
        } else {
            throw new ServiceNotReachableException(MASTER_DATA_SERVICE_NOT_AVAILABLE);
        }
        return null;
    }

    /**
     * Get All Shop Locations
     *
     *
     * @return ShopLocationDto
     */
    public List<ShopLocationDto> getAllShopLocations() {
        // ShopLocationService
        ResponseEntity<List<ShopLocationDto>> responseEntity = masterServiceClient.getAllShopLocations(getBearerToken());

        if (responseEntity.getStatusCodeValue() == HttpStatus.OK.value()) {
            // ShopLocationDto
            if (Objects.nonNull(responseEntity.getBody())) {
                return responseEntity.getBody();
            }
        } else {
            throw new ServiceNotReachableException(MASTER_DATA_SERVICE_NOT_AVAILABLE);
        }
        return null;
    }

    /**
     * Get FleetAssetDto by Asset UUID
     *
     * @param assetUuid assetUuid
     * @return List of FleetAssetDto
     */
    public List<FleetAssetDto> getFleetAssetsByAssetUuid(String assetUuid) {
        // ShopLocationService
        ResponseEntity<List<FleetAssetDto>> responseEntity = masterServiceClient.fetchFleetAssetsByAssetUuid(assetUuid, getBearerToken());
        if (responseEntity.getStatusCodeValue() == HttpStatus.OK.value()) {
            // ShopLocationDto
            if (Objects.nonNull(responseEntity.getBody())) {
                return responseEntity.getBody();
            }
        } else {
            throw new ServiceNotReachableException(MASTER_DATA_SERVICE_NOT_AVAILABLE);
        }
        return null;
    }

    public Event fetchEventByUnitId(String unitId) {

        // Fetch Asset uuid by unit number
        UUID assetUuid = fetchAssetUuidByUnitId(unitId);
        // Fetch Shopped Event for the asset
        Event event = eventRepository.findByAssetUuidAndStatusEqualsIgnoreCase(assetUuid, StatusList.SHOPPED.name());

        return event;
    }

    public List<EventWorkItem> fetchShoppingEventWorkItemsByUnitId(Event event) {

        // Check if Event is not null
        if (Objects.nonNull(event)) {
            // Fetch EventWorkItems
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEvent(event);

            return eventWorkItems;
        }

        return Arrays.asList();
    }

    /**
     * Validate and Get ModificationType
     *
     * @param modificationDto ModificationDto
     * @return ModificationType
     */
    public ModificationType validateAndGetModificationType(ModificationDto modificationDto) {
        if (Objects.nonNull(modificationDto.getModificationType())) {
            ModificationType modificationType = modificationTypeRepository.findByUuid(eventSupport.getUuidFromString(modificationDto.getModificationType().getUuid()));
            if (Objects.nonNull(modificationType)) {
                return modificationType;
            }
            throw new ResourceNotFoundException(String.format(MODIFICATION_TYPE_NOT_AVAILABLE, modificationDto.getModificationType().getUuid()));
        }
        throw new ResourceNotFoundException(MODIFICATION_TYPE_MANDATORY);
    }

    public Set<AssetOwnerDto> fetchAssetOwnersByAssetUuids(Set<UUID> assetUuids) {
        Set<AssetOwnerDto> body = masterServiceClient.fetchAssetOwnersByAssetUuids(assetUuids, getBearerToken());
        return body;
    }

    public Set<MetaTagCodeDto> fetchMetaTagCodesByMetaShortName(List<String> metaShortNames) {
        Set<MetaTagCodeDto> body = masterServiceClient.getAllMetaTagCodesByMetaTagShortName(metaShortNames, getBearerToken());
        return body;
    }

    public LinkedHashMap<String, String> getShopLocationNamesMap(Set<UUID> shopLocationUuids) {
        return masterServiceClient.getShopLocationNamesMap(shopLocationUuids, getBearerToken());
    }

    public String sendAlertMail(AlertSendEmailRequestDto alertSendEmailRequestDto) {
        String alerts = alertServiceClient.createAlerts(alertSendEmailRequestDto);
        return StringUtils.isNotBlank(alerts) ? alerts : StringUtils.EMPTY;
    }

    public LinkedHashSet<EventUnitIdDto> getEventAndUnitInformation(List<EventDto> eventDtos, Set<UUID> assetUuids, Map<UUID, UnitInfoDto> unitIdMap) {
        if(CollectionUtils.isEmpty(unitIdMap.keySet())) {
            unitIdMap.putAll(getUuidUnitInfoDtoMap(fetchAssetOwnersByAssetUuids(assetUuids)));
        }
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(eventDtos.stream().map(EventDto::getEventWorkItemUid).collect(Collectors.toSet()));
        Map<UUID, EventWorkItem> eventWorkItemMap = eventWorkItems.stream().filter(eventWorkItem ->
                ObjectUtils.isNotEmpty(eventWorkItem.getEvent())).collect(Collectors.toMap(eventWorkItem ->
                eventWorkItem.getEvent().getUuid(), Function.identity()));

        LinkedHashSet<EventUnitIdDto> eventUnitIdDtos = eventDtos.stream().map(eventDto -> {
            EventUnitIdDto eventUnitIdDto = new EventUnitIdDto();
            eventUnitIdDto.setUnitInfo(unitIdMap.get(eventSupport.getUuidFromString(eventDto.getAssetUuid())));
            eventUnitIdDto.setEvent(eventDto);
            UUID eventUuid = eventSupport.getUuidFromString(eventDto.getUuid());
            if(eventWorkItemMap.containsKey(eventUuid)) {
                EventWorkItem workItem = eventWorkItemMap.get(eventUuid);
                /*if ((ObjectUtils.isNotEmpty(workItem.getShoppingEvent())) || (ObjectUtils.isNotEmpty(
                        workItem.getDuplicateEventWorkItemId()) && StringUtils.equalsIgnoreCase(eventDto.getStatus(), StatusList.CLOSED.name()))) {
                    eventUnitIdDto.setShoppedFlag(true);
                }*/
                eventUnitIdDto.setShoppedFlag(false);
                boolean isShoppingEventEmpty = ObjectUtils.isEmpty(workItem.getShoppingEvent());
                String eventStatus = eventDto.getStatus();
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

        return eventUnitIdDtos;
    }

    public Map<UUID, UnitInfoDto> getUuidUnitInfoDtoMap(Set<AssetOwnerDto> assetOwnerDtos) {
        Map<UUID, UnitInfoDto> unitInfoMap = new HashMap<>();
        assetOwnerDtos.forEach(assetOwnerDto -> {
            unitInfoMap.put(eventSupport.getUuidFromString(assetOwnerDto.getAsset().getUuid()), mapUnitInfo(assetOwnerDto));
        });
        return unitInfoMap;
    }

    public Map<UUID, UnitInfoDto> getUuidUnitInfoDtoMapFromAssetOwnerSummary(Set<AssetOwnerSummary> assetOwnerSummarySet) {
        Map<UUID, UnitInfoDto> unitInfoMap = new HashMap<>();
        assetOwnerSummarySet.forEach(assetOwnerSummary -> {
            unitInfoMap.put(assetOwnerSummary.getAssetUuid(), mapUnitInfo(assetOwnerSummary));
        });
        return unitInfoMap;
    }

    public MetaTagCodeDto getMetaTagCodeByUuid(String uuid) {
        MetaTagCodeDto body = masterServiceClient.getMetaDataByUuid(uuid, getBearerToken());
        return body;
    }

    public MetaTagCodeDto getMetaTagCodeById(Long id) {
        MetaTagCodeDto body = masterServiceClient.getMetaTagCodeById(id, getBearerToken());
        return body;
    }

    public List<EventUnitIdDto> getEventUnitIds(Set<EventDto> eventDtoSet) {
        List<EventUnitIdDto> body = masterServiceClient.getEventUnitIdsWithEvents(eventDtoSet, getBearerToken());
        return body;
    }

    private UnitInfoDto mapUnitInfo(AssetOwnerDto assetOwnerDto) {

        UnitInfoDto unitInfoDto = new UnitInfoDto();
        unitInfoDto.setUnitId(assetOwnerDto.getUnitId());
        if (Objects.nonNull(assetOwnerDto.getAsset().getModel())) {
            unitInfoDto.setModelCode(assetOwnerDto.getAsset().getModel().getModelCode());
        }
        if (Objects.nonNull(assetOwnerDto.getOperatorOrganization())) {
            unitInfoDto.setOrganization(assetOwnerDto.getOperatorOrganization().getName());
        }

        return unitInfoDto;
    }

    private UnitInfoDto mapUnitInfo(AssetOwnerSummary assetOwnerSummary) {

        UnitInfoDto unitInfoDto = new UnitInfoDto();
        unitInfoDto.setUnitId(assetOwnerSummary.getUnitId());
        unitInfoDto.setModelCode(assetOwnerSummary.getModelCode());
        unitInfoDto.setOrganization(assetOwnerSummary.getOrganization());

        return unitInfoDto;
    }

    public List<MetaTagCodeDto> getAllMetaTagCodes() {
        List<MetaTagCodeDto> body = masterServiceClient.getAllMetaTagCodes(getBearerToken());
        return body;
    }

    public List<UUID> getMetaTagCodeUuidsByGroupName(String groupName) {
        List<UUID> body = masterServiceClient.getMetaTAgCodeUuidsByGroup(groupName, getBearerToken());
        return body;
    }

    public Map<String, UUID> getUnitAssetUuidMap() {
        Map<String, UUID> body = masterServiceClient.getUnitAssetUuidMap(getBearerToken());
        return body;
    }


    public Set<AssetOwnerDto> getAssetOwnersByFleetUuids(Set<UUID> fleetUuids) {
        Set<AssetOwnerDto> body = masterServiceClient.getAssetOwnersByFleetUuids(fleetUuids, getBearerToken());
        return body;
    }

    public Set<AssetOwnerSummary> assetLookUpV2_1(String searchItem, Set<UUID> fleetUuids, boolean assetFlag) {
        Set<AssetOwnerSummary> body = masterServiceClient.assetLookUpV2_1(searchItem, fleetUuids, assetFlag, getBearerToken());
        return body;
    }

    public List<SelectedMetaTagCodesResponseDto> fetchAllSelectedMetaTagCodesForEventWorkItem(List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList, Set<String> workItemTypeValues) {
        return masterServiceClient.fetchAllSelectedMetaTagCodesForEventWorkItem(eventWorkItemMetaTagsDtoList, workItemTypeValues, getBearerToken());
    }

    public Map<String, Set<UUID>> getMetaTagCodeIdsForWorkItemTypes(List<String> workItemTypeUuids, String workItemTypeParameter) {
        return masterServiceClient.getMetaTagCodesForWorkItemTypes(workItemTypeUuids, workItemTypeParameter, getBearerToken());
    }

    public Boolean checkAllCreateMetaTagCodesSavedForWorkItemType(Set<UUID> metaTagCodeUuids, Set<String> workItemTypeValues, String assetUuid) {
        return masterServiceClient.checkAllCreateMetaTagCodesSavedForWorkItemType(metaTagCodeUuids, workItemTypeValues, assetUuid, getBearerToken());
    }

    public static EventImportDto mapEventsExcelImportDtoToEventImportDto(EventsExcelImportDto eventsExcelImportDto) {
        EventImportDto eventImportDto = new EventImportDto();

        eventImportDto.setUnitId(eventsExcelImportDto.getAssetGUID());
        eventImportDto.setEventTypeCode(eventsExcelImportDto.getIncidentType());
        eventImportDto.setRrDefectLevel(eventsExcelImportDto.getReportedDefectLevel());
        eventImportDto.setRrFailCode(eventsExcelImportDto.getIncidentCode());
        eventImportDto.setFailureDescription(eventsExcelImportDto.getIncidentDescription());
        eventImportDto.setFailureDateTime(eventsExcelImportDto.getIncidentDate());
        eventImportDto.setFailureLocation(eventsExcelImportDto.getIncidentLocation());
        eventImportDto.setCreatedUserId(eventsExcelImportDto.getCreatedByUser());
        eventImportDto.setReleaseDateTime(eventsExcelImportDto.getReleaseDate());
        eventImportDto.setRepairLocation(eventsExcelImportDto.getRepairLocation());
        eventImportDto.setRepairDescription(eventsExcelImportDto.getRepairDescription());
        eventImportDto.setReleaseUserId(eventsExcelImportDto.getClosedByUser());
        if(StringUtils.isNotBlank(eventsExcelImportDto.getNotificationId())) {
            eventImportDto.setXRefHistoryId(eventsExcelImportDto.getNotificationId());
        }
        //eventImportDto.setComment();

        return eventImportDto;
    }

    private String getBearerToken() {
        return BEARER + tokenWrapper.getToken();
    }

    // Utility method to check if a string is a valid UUID
    public static boolean isValidUUID(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

}
