package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.TurnOverWorkItemMetatagsDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemMetaTags;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemMetaTagsRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ApplicationException;
import com.progressrail.lts.masterdata.common.dto.MetaTagCodeDto;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Component
public class MetaTagCodeSupport {

    @Autowired
    private EventWorkItemMetaTagsRepository eventWorkItemMetaTagsRepository;

    @Autowired
    private EventsUtils eventsUtils;

    public Map<UUID, MetaTagCodeDto> getPredictionCodesMap(Set<MetaTagCodeDto> predictMetaTagCodes) {
        Map<UUID, MetaTagCodeDto> predictMetaTagCodesMap = new HashMap<>();
        predictMetaTagCodes.stream().forEach(predictMetaTagCode -> predictMetaTagCodesMap.put(
                UUID.fromString(predictMetaTagCode.getUuid()), predictMetaTagCode));

        return predictMetaTagCodesMap;
    }

    public void deleteExistingMetaTagCodes(List<UUID> deleteMetaTagCodes, UUID workItemUuid, String lastUpdatedBy) {
        if (CollectionUtils.isNotEmpty(deleteMetaTagCodes)) {
            try {
                List<EventWorkItemMetaTags> existingEventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                        .findAllByEventWorkItem_UuidEqualsAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
                                workItemUuid, deleteMetaTagCodes, StatusList.Active.name(), false);

                if(CollectionUtils.isNotEmpty(existingEventWorkItemMetaTags)) {
                    existingEventWorkItemMetaTags.forEach(eventWorkItemMetaTag -> {
                        eventWorkItemMetaTag.setStatus(StatusList.InActive.name());
                        eventWorkItemMetaTag.setDeleted(true);
                        eventWorkItemMetaTag.setLastUpdatedBy(lastUpdatedBy);
                        eventWorkItemMetaTag.setLastUpdatedDate(new Date());
                    });

                    eventWorkItemMetaTagsRepository.saveAll(existingEventWorkItemMetaTags);
                }
            } catch (Exception e) {
                throw new ApplicationException(EVENT_WORK_ITEM_META_TAGS_DELETE_FAILED);
            }
        }
    }

    public void deleteExistingMetaTagCodesV2(Map<String, List<UUID>> deleteMetaTagCodesMap, Set<UUID> workItemUuids, String lastUpdatedBy, UUID parentWorkItemUuid) {
        try {
            deactivateMetaTags(deleteMetaTagCodesMap, CREATE, Set.of(parentWorkItemUuid), lastUpdatedBy);
            deactivateMetaTags(deleteMetaTagCodesMap, CLOSE, workItemUuids, lastUpdatedBy);
            deactivateMetaTags(deleteMetaTagCodesMap, OTHER, workItemUuids, lastUpdatedBy);

        } catch (Exception e) {
            throw new ApplicationException(EVENT_WORK_ITEM_META_TAGS_DELETE_FAILED);
        }
    }

    private void deactivateMetaTags(Map<String, List<UUID>> deleteMetaTagCodesMap,
                                    String key,
                                    Set<UUID> workItemUuids,
                                    String lastUpdatedBy) {
        if (deleteMetaTagCodesMap.containsKey(key)) {
            List<UUID> uuidList = deleteMetaTagCodesMap.get(key);

            List<EventWorkItemMetaTags> existingTags = eventWorkItemMetaTagsRepository
                    .findAllByEventWorkItem_UuidInAndMetaTagCodeUuidInAndStatusEqualsAndDeleted(
                            workItemUuids, uuidList, StatusList.Active.name(), false);

            if (CollectionUtils.isNotEmpty(existingTags)) {
                existingTags.forEach(tag -> {
                    tag.setStatus(StatusList.InActive.name());
                    tag.setDeleted(true);
                    tag.setLastUpdatedBy(lastUpdatedBy);
                    tag.setLastUpdatedDate(new Date());
                });

                eventWorkItemMetaTagsRepository.saveAll(existingTags);
            }
        }
    }



    public TurnOverWorkItemMetatagsDto mapEventWorkItemMetaTagsToTurnOverWorkItemMetatagsDto(EventWorkItemMetaTags eventWorkItemMetaTags, Map<String, MetaTagCodeDto> metaTagCodeMap) {
        TurnOverWorkItemMetatagsDto turnOverWorkItemMetatagsDto = TurnOverWorkItemMetatagsDto.builder().build();

        turnOverWorkItemMetatagsDto.setUuid(String.valueOf(eventWorkItemMetaTags.getUuid()));
        turnOverWorkItemMetatagsDto.setMetaDate(eventWorkItemMetaTags.getMetaDate());
        turnOverWorkItemMetatagsDto.setMetaTagText(eventWorkItemMetaTags.getMetaTagText());
        turnOverWorkItemMetatagsDto.setMetaTagCodeUuid(String.valueOf(eventWorkItemMetaTags.getMetaTagCodeUuid()));
        turnOverWorkItemMetatagsDto.setStatus(eventWorkItemMetaTags.getStatus());
        turnOverWorkItemMetatagsDto.setIsDeleted(eventWorkItemMetaTags.getDeleted());
        turnOverWorkItemMetatagsDto.setCreatedBy(eventWorkItemMetaTags.getCreatedBy());
        turnOverWorkItemMetatagsDto.setLastUpdatedBy(eventWorkItemMetaTags.getLastUpdatedBy());
        turnOverWorkItemMetatagsDto.setCreatedDate(eventWorkItemMetaTags.getCreatedDate());
        turnOverWorkItemMetatagsDto.setLastUpdatedDate(eventWorkItemMetaTags.getLastUpdatedDate());
        turnOverWorkItemMetatagsDto.setMetaTagCodeDto(metaTagCodeMap.get(turnOverWorkItemMetatagsDto.getMetaTagCodeUuid()));

        return turnOverWorkItemMetatagsDto;
    }

    public EventWorkItemMetaTags mapEventWorkItemMetaTagForDeferred(EventWorkItemMetaTags eventWorkItemMetaTag, EventWorkItem eventWorkItem, String updatedBy) {
        EventWorkItemMetaTags newEventWorkItemMetaTag = new EventWorkItemMetaTags();

        newEventWorkItemMetaTag.setDeleted(false);
        newEventWorkItemMetaTag.setMetaDate(eventWorkItemMetaTag.getMetaDate());
        newEventWorkItemMetaTag.setMetaTagText(eventWorkItemMetaTag.getMetaTagText());
        newEventWorkItemMetaTag.setMetaTagCodeUuid(eventWorkItemMetaTag.getMetaTagCodeUuid());
        newEventWorkItemMetaTag.setEventWorkItem(eventWorkItem);
        newEventWorkItemMetaTag.setLastUpdatedBy(updatedBy);
        newEventWorkItemMetaTag.setLastUpdatedDate(new Date());
        newEventWorkItemMetaTag.setStatus(StatusList.Active.name());
        newEventWorkItemMetaTag.setCreatedBy(eventWorkItemMetaTag.getCreatedBy());
        newEventWorkItemMetaTag.setCreatedDate(eventWorkItemMetaTag.getCreatedDate());

        return newEventWorkItemMetaTag;
    }

    public EventWorkItemMetaTags prepareEventWorkItemMetaTags(EventWorkItem updatedEventWorkItem, String metaTagCodeUuid, String metaTagText, String createdBy) {
        EventWorkItemMetaTags eventWorkItemMetaTags = new EventWorkItemMetaTags();
        eventWorkItemMetaTags.setEventWorkItem(updatedEventWorkItem);
        eventWorkItemMetaTags.setMetaTagCodeUuid(eventsUtils.getUuidFromString(metaTagCodeUuid));
        eventWorkItemMetaTags.setMetaTagText(metaTagText);
        eventWorkItemMetaTags.setStatus(StatusList.Active.name());
        eventWorkItemMetaTags.setDeleted(Boolean.FALSE);
        eventWorkItemMetaTags.setCreatedBy(createdBy);
        eventWorkItemMetaTags.setLastUpdatedBy(createdBy);
        return eventWorkItemMetaTags;
    }
}
