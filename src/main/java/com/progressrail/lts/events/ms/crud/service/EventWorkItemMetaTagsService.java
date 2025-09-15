package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemMetaTags;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemMetaTagsRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.service.exception.*;
import com.progressrail.lts.events.ms.support.*;
import com.progressrail.lts.masterdata.common.dto.MetaTagCodeDto;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.codehaus.plexus.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Service
public class EventWorkItemMetaTagsService {

    @Autowired
    private EventWorkItemMetaTagsRepository eventWorkItemMetaTagsRepository;
    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventWorkItemMetaTagsSupport eventWorkItemMetaTagsSupport;

    @Autowired
    private MetaTagCodeSupport metaTagCodeSupport;

    public List<EventWorkItemMetaTagsDto> getAll() {
        List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtos = new ArrayList<>();
        eventWorkItemMetaTagsRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> eventWorkItemMetaTagsDtos.add(eventWorkItemMetaTagsSupport
                .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(x)));

        return eventWorkItemMetaTagsDtos;
    }

    public EventWorkItemMetaTagsDto getByUuid(@NonNull final String uuid) {
        return eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTagsRepository
                .findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public EventWorkItemMetaTagsDto createEventWorkItemMetaTags(final EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        List<EventWorkItemMetaTags> existingEventWorkItemMetaTags = getExistingEventWorkItemMetaTagsWithMetaTagCode(eventWorkItemMetaTagsDto);
        EventWorkItemMetaTagsDto createdEventWorkItemMetaTagsDto = eventWorkItemMetaTagsSupport
                .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTagsRepository.save(eventWorkItemMetaTagsSupport
                        .mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTags(eventWorkItemMetaTagsDto)));

        updateExistingWorkItemMetaTags(existingEventWorkItemMetaTags);

        return createdEventWorkItemMetaTagsDto;
    }

    public List<EventWorkItemMetaTagsDto> createEventWorkItemMetaTagsList(final List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList) {

        List<EventWorkItemMetaTagsDto> createdEventWorkItemMetaTagsList = new ArrayList<>();
        List<EventWorkItemMetaTags> existingEventWorkItemMetaTags = new ArrayList<>();
        Map<String, List<EventWorkItemMetaTagsDto>> eventWorkItemMetaTagsMap = eventWorkItemMetaTagsDtoList.stream()
                .collect(Collectors.groupingBy(EventWorkItemMetaTagsDto::getMetaTagCodeUuid));
        List<EventWorkItemMetaTags> eventWorkItemMetaTagsList = new ArrayList<>();
        eventWorkItemMetaTagsMap.keySet().forEach(
                key -> {
                    List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtos = eventWorkItemMetaTagsMap.get(key);
                    Map<String, List<EventWorkItemMetaTagsDto>> finalMap = eventWorkItemMetaTagsDtos.stream()
                            .collect(Collectors.groupingBy(ewmt -> ewmt.getEventWorkItem().getUuid()));
                    finalMap.keySet().forEach(
                            innerKey -> {
                                EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto = finalMap
                                        .get(innerKey).stream().findFirst().get();
                                existingEventWorkItemMetaTags.addAll(getExistingEventWorkItemMetaTagsWithMetaTagCode(eventWorkItemMetaTagsDto));
                                eventWorkItemMetaTagsList.add(eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTags(eventWorkItemMetaTagsDto));
                            }
                    );

                });
        Iterable<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository.saveAll(eventWorkItemMetaTagsList);
        updateExistingWorkItemMetaTags(existingEventWorkItemMetaTags);
        eventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> createdEventWorkItemMetaTagsList.add(eventWorkItemMetaTagsSupport
                .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTag)));

        return createdEventWorkItemMetaTagsList;
    }

    public List<EventWorkItemMetaTagsDto> createEventWorkItemMetaTagsListV2(final List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList, Map<String, EventWorkItem> eventWorkItemMap) {

        List<EventWorkItemMetaTagsDto> createdDtoList = new ArrayList<>();
        List<EventWorkItemMetaTags> existingEntities = new ArrayList<>();
        List<EventWorkItemMetaTags> toSaveEntities = new ArrayList<>();

        Map<String, List<EventWorkItemMetaTags>> existingMetaTagsMap = getExistingEventWorkItemMetaTagsWithMetaTagCodes(eventWorkItemMetaTagsDtoList);

        // Group by MetaTagCodeUuid and then by EventWorkItem UUID
        eventWorkItemMetaTagsDtoList.stream()
                .collect(Collectors.groupingBy(EventWorkItemMetaTagsDto::getMetaTagCodeUuid))
                .values()
                .forEach(metaTagGroup -> metaTagGroup.stream()
                        .collect(Collectors.groupingBy(dto -> dto.getEventWorkItem().getUuid()))
                        .values()
                        .forEach(eventWorkItemGroup -> eventWorkItemGroup.stream()
                                .findFirst()
                                .ifPresent(dto -> {
                                    String key = dto.getEventWorkItem().getUuid() + "_" + dto.getMetaTagCodeUuid();
                                    existingEntities.addAll(
                                            //getExistingEventWorkItemMetaTagsWithMetaTagCode(dto)
                                            existingMetaTagsMap.getOrDefault(key, Collections.emptyList())
                                    );
                                    toSaveEntities.add(
                                            eventWorkItemMetaTagsSupport
                                                    .mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTagsV2(dto, eventWorkItemMap)
                                    );
                                }))
                );

        // Save new entities
        Iterable<EventWorkItemMetaTags> savedEntities = eventWorkItemMetaTagsRepository.saveAll(toSaveEntities);

        // Update existing ones
        updateExistingWorkItemMetaTags(existingEntities);

        // Map back to DTOs
        savedEntities.forEach(entity ->
                createdDtoList.add(eventWorkItemMetaTagsSupport
                        .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(entity)));

        return createdDtoList;
    }


    public EventWorkItemMetaTagsDto updateByUuid(@NonNull final String uuid, EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        EventWorkItemMetaTags eventWorkItemMetaTags = eventWorkItemMetaTagsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTags(eventWorkItemMetaTags, eventWorkItemMetaTagsDto);

        return eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTagsRepository.save(eventWorkItemMetaTags));
    }

    public EventWorkItemMetaTagsDto deleteByUuid(@NonNull final String uuid) {
        EventWorkItemMetaTags eventWorkItemMetaTags  = eventWorkItemMetaTagsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventWorkItemMetaTags.setDeleted(true);
        eventWorkItemMetaTags.setStatus(StatusList.InActive.name());
        return eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTagsRepository.save(eventWorkItemMetaTags));
    }

    /**
     * Tag WORKED meta_tag_code to EventWorkItem
     *
     * @param eventWorkItemId EventWorkItemId
     * @param metaTagCodeUUID MetaTagCodeUUID
     * @param checked Boolean
     * @return EventWorkItemMetaTagsDto
     */
    public EventWorkItemMetaTagsDto tagWorkItem(Long eventWorkItemId, String metaTagCodeUUID, Boolean checked, String updatedBy) {

        // Fetch EventWorkItem by eventWorkItemId
        EventWorkItem eventWorkItem = getEventWorkItem(eventWorkItemId);
        EventWorkItemMetaTags eventWorkItemMetaTags =
                eventWorkItemMetaTagsRepository.findByEventWorkItemAndMetaTagCodeUuid(eventWorkItem, eventSupport
                        .getUuidFromString(metaTagCodeUUID));
        // Check if WORKED meta_tag_code
        if (checked) {
            if(Objects.nonNull(eventWorkItemMetaTags)) {
                eventWorkItemMetaTags.setStatus(StatusList.Active.name());
                return updateOrSaveEventWorkItemMetaTags(eventWorkItemMetaTags);
            } else {
                return updateOrSaveEventWorkItemMetaTags(prepareEventWorkItemMetaTags(eventWorkItem, metaTagCodeUUID, null, updatedBy));
            }
        } // Make EventWorkItemMetaTags InActive
        else {
            eventWorkItemMetaTags.setStatus(StatusList.InActive.name());
            return updateOrSaveEventWorkItemMetaTags(eventWorkItemMetaTags);
        }
    }

    /**
     * Rest worked status
     *
     * @param workStatusUpdates workStatusUpdates
     * @return List of EventWorkItemMetaTagsDto
     */
    public List<EventWorkItemMetaTagsDto> resetWorkedStatus(List<WorkStatusUpdateDto> workStatusUpdates) {

        // Initial list
        List<EventWorkItemMetaTagsDto> updatedEventWorkItemMetaTags = new ArrayList<>();

        // EventWorkItemIds
        Set<Long> eventWorkItemIds = workStatusUpdates.stream().map(WorkStatusUpdateDto::getEventWorkItemId).collect(Collectors.toSet());

        // MetaTagCodeUUIDs
        Set<UUID> metaTagCodeUUIDs = workStatusUpdates.stream().map(WorkStatusUpdateDto::getMetaTagCodeUUID).collect(Collectors.toSet());

        // EventWorkItemMetaTags Set
        Set<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findAllByEventWorkItem_EventWorkItemIdInAndMetaTagCodeUuidIn(eventWorkItemIds, metaTagCodeUUIDs);

        eventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {

            // Update status
            eventWorkItemMetaTag.setStatus(StatusList.InActive.name());

            // Add to update list
            updatedEventWorkItemMetaTags.add(updateOrSaveEventWorkItemMetaTags(eventWorkItemMetaTag));
        });
        return updatedEventWorkItemMetaTags;
    }

    /**
     * Batch tag NOT WORKED meta_tag_code
     *
     * @param tagUnitDto TagUnitDto
     * @return List of EventWorkItemMetaTagsDto
     */
    public List<EventWorkItemMetaTagsDto> batchTagWorkItem(TagUnitDto tagUnitDto) {
        List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList = new ArrayList<>();
        if (CollectionUtils.isNotEmpty(tagUnitDto.getEventWorkItems())) {
            tagUnitDto.getEventWorkItems().forEach(eventWorkItemId -> {
                // Fetch EventWorkItem by eventWorkItemId
                EventWorkItem eventWorkItem = eventWorkItemRepository.findByEventWorkItemId(eventWorkItemId);
                EventWorkItemMetaTags eventWorkItemMetaTags =
                        eventWorkItemMetaTagsRepository.findByEventWorkItemAndMetaTagCodeUuid(eventWorkItem,
                                eventSupport.getUuidFromString(tagUnitDto.getMetaTagCodeUUID()));
                eventWorkItemMetaTags.setStatus(StatusList.InActive.name());
                EventWorkItemMetaTags updatedWorkItemMetaTags = eventWorkItemMetaTagsRepository.save(eventWorkItemMetaTags);
                eventWorkItemMetaTagsDtoList.add(eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(updatedWorkItemMetaTags));
            });
        }
        return eventWorkItemMetaTagsDtoList;
    }

    public Map<Long, List<WorkItemMetaTagCreatedDto>> getMetaTagCodesForEventWorkItem(Set<Long> eventWorkItemUids) {
        Set<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findAllByEventWorkItem_EventWorkItemIdInAndStatusEquals(
                eventWorkItemUids, StatusList.Active.name());
        Map<Long, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap = eventWorkItemMetaTags.stream()
                .collect(Collectors.groupingBy(eventWorkItemMetaTag -> eventWorkItemMetaTag
                        .getEventWorkItem().getEventWorkItemId()));
        Map<Long, List<WorkItemMetaTagCreatedDto>> metaTagCodesMap = new HashMap<>();
        eventWorkItemMetaTagsMap.keySet().forEach(key ->
            metaTagCodesMap.put(key, eventWorkItemMetaTagsMap.get(key).stream()
                    //.map(EventWorkItemMetaTags::getMetaTagCodeUuid)
                    .map(workItemMetaTag -> {
                        WorkItemMetaTagCreatedDto workItemMetaTagCreatedDto = new WorkItemMetaTagCreatedDto();
                        workItemMetaTagCreatedDto.setCreatedDate(workItemMetaTag.getCreatedDate());
                        workItemMetaTagCreatedDto.setUuid(workItemMetaTag.getMetaTagCodeUuid());

                        return workItemMetaTagCreatedDto;
                    })
                    .collect(Collectors.toList()))
        );

        return metaTagCodesMap;
    }

    public EventWorkItemMetaTagsDto addPredictionToEventWorkItem(Long eventWorkItemId, UUID metaTagCodeUuid, String reason, String updatedBy) {

        EventWorkItem eventWorkItem = getEventWorkItem(eventWorkItemId);
        Set<MetaTagCodeDto> predictMetaTagCodes = eventsSupport.fetchMetaTagCodesByMetaShortName(List.of(META_TAG_PREDICT_SHORT_NAME));
        Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap = metaTagCodeSupport.getPredictionCodesMap(predictMetaTagCodes);
        EventWorkItemMetaTags existingPredictionEventWorkItemMetaTag = eventWorkItemMetaTagsRepository
                .findByEventWorkItem_EventWorkItemIdEqualsAndMetaTagCodeUuidInAndStatusEquals(eventWorkItemId,
                        predictMetaTagCodesMap.keySet(), StatusList.Active.name());
        if (Objects.nonNull(metaTagCodeUuid)) {
            if (!predictMetaTagCodesMap.containsKey(metaTagCodeUuid)) {
                throw new NotAPredictionMetaTagCodeException(INVALID_PREDICTION_ERROR_MESSAGE);
            }
            MetaTagCodeDto newMetaTagCode = predictMetaTagCodesMap.get(metaTagCodeUuid);
            if (Objects.nonNull(existingPredictionEventWorkItemMetaTag)) {
                MetaTagCodeDto oldMetaTagCode = predictMetaTagCodesMap.get(existingPredictionEventWorkItemMetaTag.getMetaTagCodeUuid());
                if (oldMetaTagCode.getCode() > newMetaTagCode.getCode()) {
                    updateOldPredictionEventWorkItemMetaTagToInactive(existingPredictionEventWorkItemMetaTag);
                } else if (oldMetaTagCode.getCode() == newMetaTagCode.getCode()) {
                    throw new UpdatingSamePredictionException(PREDICTION_SAME_ERROR_MESSAGE);
                } else {
                    checkReasonAndUpdatePredictionEventWorkItemMetaTag(reason, existingPredictionEventWorkItemMetaTag);
                }
            }
            return updateOrSaveEventWorkItemMetaTags(prepareEventWorkItemMetaTags(eventWorkItem,
                    newMetaTagCode.getUuid(), new Date(), updatedBy));
        } else {
            if (Objects.nonNull(existingPredictionEventWorkItemMetaTag)) {
                checkReasonAndUpdatePredictionEventWorkItemMetaTag(reason, existingPredictionEventWorkItemMetaTag);
                return null;
            } else {
                throw new DropPredictionMetaTagCodeException(DROP_PREDICTION_ERROR_MESSAGE);
            }
        }
    }

    public EventWorkItemMetaTagsDto createOrUpdateEventWorkItemMetaTags(boolean createFlag, EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {

        if(Objects.nonNull(eventWorkItemMetaTagsDto.getEventWorkItem()) && StringUtils.isNotBlank(
                eventWorkItemMetaTagsDto.getEventWorkItem().getUuid())) {
            if (!createFlag) {
                List<EventWorkItemMetaTags> existingEventWorkItemMetaTags = getExistingEventWorkItemMetaTags(
                        eventWorkItemMetaTagsDto.getEventWorkItem().getUuid());
                updateExistingWorkItemMetaTags(existingEventWorkItemMetaTags);
            }

            EventWorkItemMetaTagsDto createdEventWorkItemMetaTagsDto = eventWorkItemMetaTagsSupport
                    .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTagsRepository.save(
                            eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsDtoToEventWorkItemMetaTags(eventWorkItemMetaTagsDto)));

            return createdEventWorkItemMetaTagsDto;
        } else {
            throw new ValidationException(EVENT_WORK_ITEM_MANDATORY_ERROR_MESSAGE);
        }
    }

    public List<EventWorkItemMetaTagsDto> getEventWorkItemMetaTagsByEventWorkItem(Long eventWorkItemUid){
        List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsAndDeleted(eventWorkItemUid, StatusList.Active.name(), false);
        return eventWorkItemMetaTags.stream().map(eventWorkItemMetaTag -> eventWorkItemMetaTagsSupport
                .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTag)).collect(Collectors.toList());
    }

    public List<EventWorkItemMetaTagsDto> getEventWorkItemMetaTagsByEventWorkItemV2(Long eventWorkItemUid){
        List<EventWorkItemMetaTags> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsAndDeleted(eventWorkItemUid, StatusList.Active.name(), false);

        // Fetch child workItems which are active and remove the common meta tag code id and add remaining to the previous list

        Set<EventWorkItem> childWorkItems = eventWorkItemRepository.findAllByDuplicateEventWorkItemIdEqualsAndStatusIsNotAndDeleted(
                eventWorkItemUid, StatusList.InActive.name(), false);
        Set<Long> childWorkItemIds = childWorkItems.stream().map(EventWorkItem::getEventWorkItemId).collect(Collectors.toSet());
        Set<EventWorkItemMetaTags> childWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findAllByEventWorkItem_EventWorkItemIdInAndStatusEquals(childWorkItemIds, StatusList.Active.name());

        if(CollectionUtils.isNotEmpty(childWorkItemMetaTags)) {
            Map<UUID, List<EventWorkItemMetaTags>> metaTagCodeMap = eventWorkItemMetaTags.stream().collect(Collectors
                    .groupingBy(EventWorkItemMetaTags::getMetaTagCodeUuid));

            childWorkItemMetaTags.forEach(child -> {
                if(!metaTagCodeMap.containsKey(child.getMetaTagCodeUuid())) {
                    metaTagCodeMap.put(child.getMetaTagCodeUuid(), List.of(child));
                }
            });
            Set<EventWorkItemMetaTags> finalWorkItemMetaTags = metaTagCodeMap.values().stream().flatMap(List::stream).collect(Collectors.toSet());

            return finalWorkItemMetaTags.stream().map(eventWorkItemMetaTag -> eventWorkItemMetaTagsSupport
                    .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTag)).collect(Collectors.toList());
        }

        return eventWorkItemMetaTags.stream().map(eventWorkItemMetaTag -> eventWorkItemMetaTagsSupport
                .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTag)).collect(Collectors.toList());
    }

    public void cloneEventWorkItemMetaTags(EventWorkItem deferredWorkItem, EventWorkItem eventWorkItem, String updatedBy, Map<UUID, List<EventWorkItemMetaTags>> eventWorkItemMetaTagsMap) {
        /*List<EventWorkItemMetaTags> existingEventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                .findAllByEventWorkItem_UuidEqualsAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
                        deferredEventWorkItem.getUuid(), incidentCreateMetaTagCodeUuids, StatusList.Active.name(), false);*/
        List<EventWorkItemMetaTags> existingEventWorkItemMetaTags = eventWorkItemMetaTagsMap.get(deferredWorkItem.getUuid());
        List<EventWorkItemMetaTags> eventWorkItemMetaTagsList = new ArrayList<>();
        if(CollectionUtils.isNotEmpty(existingEventWorkItemMetaTags)) {
            existingEventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {
                // New event work item meta tag
                eventWorkItemMetaTagsList.add(metaTagCodeSupport.mapEventWorkItemMetaTagForDeferred(eventWorkItemMetaTag, eventWorkItem, updatedBy));
            });

            eventWorkItemMetaTagsRepository.saveAll(eventWorkItemMetaTagsList);
        }
    }

    private void checkReasonAndUpdatePredictionEventWorkItemMetaTag(String reason, EventWorkItemMetaTags existingPredictionEventWorkItemMetaTag) {
        if (StringUtils.isBlank(reason)) {
            throw new PredictionReasonException(PREDICTION_REASON_ERROR_MESSAGE);
        } else {
            existingPredictionEventWorkItemMetaTag.setMetaTagText(reason);
            updateOldPredictionEventWorkItemMetaTagToInactive(existingPredictionEventWorkItemMetaTag);
        }
    }

    private void updateOldPredictionEventWorkItemMetaTagToInactive(EventWorkItemMetaTags existingPredictionEventWorkItemMetaTag) {
        existingPredictionEventWorkItemMetaTag.setStatus(StatusList.InActive.name());
        existingPredictionEventWorkItemMetaTag.setDeleted(true);

        eventWorkItemMetaTagsRepository.save(existingPredictionEventWorkItemMetaTag);
    }

    private EventWorkItem getEventWorkItem(Long eventWorkItemId) {
        // Fetch EventWorkItem by eventWorkItemId
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByEventWorkItemId(eventWorkItemId);
        if (Objects.isNull(eventWorkItem)) {
            throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_FOUND_FOR_ID, eventWorkItemId));
        }

        return eventWorkItem;
    }

    private EventWorkItemMetaTags prepareEventWorkItemMetaTags(EventWorkItem eventWorkItem, String metaTagCodeUUID, Date metaDate, String updatedBy) {
        EventWorkItemMetaTags eventWorkItemMetaTags = new EventWorkItemMetaTags();
        eventWorkItemMetaTags.setEventWorkItem(eventWorkItem);
        eventWorkItemMetaTags.setMetaTagCodeUuid(eventSupport.getUuidFromString(metaTagCodeUUID));
        eventWorkItemMetaTags.setMetaDate(metaDate);
        eventWorkItemMetaTags.setStatus(StatusList.Active.name());
        eventWorkItemMetaTags.setDeleted(false);
        if(StringUtils.isNotBlank(updatedBy)) {
            eventWorkItemMetaTags.setCreatedBy(updatedBy);
            eventWorkItemMetaTags.setLastUpdatedBy(updatedBy);
        } else {
            eventWorkItemMetaTags.setCreatedBy(DEFAULT_USER);
            eventWorkItemMetaTags.setLastUpdatedBy(DEFAULT_USER);
        }
        return eventWorkItemMetaTags;
    }

    private void updateExistingWorkItemMetaTags(List<EventWorkItemMetaTags> existingEventWorkItemMetaTags) {
        if(CollectionUtils.isNotEmpty(existingEventWorkItemMetaTags)) {
            existingEventWorkItemMetaTags.stream().forEach(eventWorkItemMetaTag -> {
                eventWorkItemMetaTag.setDeleted(true);
                eventWorkItemMetaTag.setStatus(StatusList.InActive.name());
            });
            eventWorkItemMetaTagsRepository.saveAll(existingEventWorkItemMetaTags);
        }
    }


    private List<EventWorkItemMetaTags> getExistingEventWorkItemMetaTagsWithMetaTagCode(EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        return eventWorkItemMetaTagsRepository.findByEventWorkItem_UuidEqualsAndMetaTagCodeUuidEqualsAndStatusEqualsAndDeleted(
                eventSupport.getUuidFromString(eventWorkItemMetaTagsDto.getEventWorkItem().getUuid()),
                eventSupport.getUuidFromString(eventWorkItemMetaTagsDto.getMetaTagCodeUuid()), StatusList.Active.name(), false);
    }

    private Map<String, List<EventWorkItemMetaTags>> getExistingEventWorkItemMetaTagsWithMetaTagCodes(
            List<EventWorkItemMetaTagsDto> dtoList) {

        // Collect unique pairs of (workItemUUID, metaTagCodeUUID)
        Set<Pair<UUID, UUID>> uniquePairs = dtoList.stream()
                .map(dto -> Pair.of(
                        eventSupport.getUuidFromString(dto.getEventWorkItem().getUuid()),
                        eventSupport.getUuidFromString(dto.getMetaTagCodeUuid())))
                .collect(Collectors.toSet());

        // Separate the UUIDs to use in a batch query
        Set<UUID> workItemUuids = uniquePairs.stream().map(Pair::getLeft).collect(Collectors.toSet());
        Set<UUID> metaTagUuids = uniquePairs.stream().map(Pair::getRight).collect(Collectors.toSet());

        // Query all matching entities in one go
        List<EventWorkItemMetaTags> rawResult = eventWorkItemMetaTagsRepository
                .findByEventWorkItemUuidInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
                        workItemUuids, metaTagUuids, StatusList.Active.name(), false);

        List<EventWorkItemMetaTags> filteredResult = rawResult.stream()
                .filter(tag -> uniquePairs.contains(
                        Pair.of(tag.getEventWorkItem().getUuid(), tag.getMetaTagCodeUuid())))
                .collect(Collectors.toList());

        // Organize result into a Map<workItemUuid_metaTagCodeUuid, List<...>>
        return filteredResult.stream().collect(Collectors.groupingBy(
                item -> item.getEventWorkItem().getUuid().toString() + "_" + item.getMetaTagCodeUuid().toString()
        ));
    }

    private List<EventWorkItemMetaTags> getExistingEventWorkItemMetaTags(String eventWorkItemUuid) {
        return eventWorkItemMetaTagsRepository.findByEventWorkItem_UuidEqualsAndStatusEqualsAndDeleted(
                eventSupport.getUuidFromString(eventWorkItemUuid), StatusList.Active.name(), false);
    }

    private EventWorkItemMetaTagsDto updateOrSaveEventWorkItemMetaTags(EventWorkItemMetaTags eventWorkItemMetaTags) {
        EventWorkItemMetaTags updatedWorkItemMetaTags = eventWorkItemMetaTagsRepository.save(eventWorkItemMetaTags);
        return eventWorkItemMetaTagsSupport.mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(updatedWorkItemMetaTags);
    }
}