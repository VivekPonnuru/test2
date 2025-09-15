package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventDto;
import com.progressrail.lts.events.common.dto.EventUnitIdDto;
import com.progressrail.lts.events.common.dto.EventWorkItemMetaTagsDto;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemMetaTagsRepository;
import com.progressrail.lts.events.ms.crud.service.AlertsAsyncService;
import com.progressrail.lts.masterdata.common.dto.FleetAssetDto;
import com.progressrail.lts.masterdata.common.dto.MetaTagCodeDto;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Component
public class AlertUtils {

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private EventSupport eventSupport;

    @Autowired private AlertsAsyncService alertsAsyncService;

    @Autowired
    private EventWorkItemMetaTagsRepository eventWorkItemMetaTagsRepository;

    @Autowired
    private EventWorkItemMetaTagsSupport eventWorkItemMetaTagsSupport;

    public void sendAlert(EventDto event, String notificationTriggerType) {
        LinkedHashSet<EventUnitIdDto> eventAndUnitInformation = eventsSupport.getEventAndUnitInformation(List.of(
                event), new HashSet<>(Arrays.asList(eventSupport.getUuidFromString(event.getAssetUuid()))), new HashMap<>());
        if (CollectionUtils.isNotEmpty(eventAndUnitInformation)) {
            Optional<EventUnitIdDto> optionalEventUnitIdDto = eventAndUnitInformation.stream().findFirst();
            if (optionalEventUnitIdDto.isPresent()) {
                EventUnitIdDto eventUnitIdDto = optionalEventUnitIdDto.get();
                List<String> fleetDescriptions = new ArrayList<>();
                List<FleetAssetDto> fleetAssetsByAssetUuid = eventsSupport.getFleetAssetsByAssetUuid(eventUnitIdDto.getEvent().getAssetUuid());
                if (CollectionUtils.isNotEmpty(fleetAssetsByAssetUuid)) {
                    fleetDescriptions.addAll(fleetAssetsByAssetUuid.stream().map(fleetAssetDto -> fleetAssetDto
                            .getFleet().getFleetDescription()).collect(Collectors.toList()));
                }
                Map<String, String> metaTextMap = new HashMap<>();
                List<EventWorkItemMetaTagsDto> eventWorkItemMetaTags = eventWorkItemMetaTagsRepository
                        .findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsAndDeleted(event
                                .getEventWorkItemUid(), StatusList.Active.name(), false).stream().map(eventWorkItemMetaTag -> eventWorkItemMetaTagsSupport
                                .mapEventWorkItemMetaTagsToEventWorkItemMetaTagsDto(eventWorkItemMetaTag)).collect(Collectors.toList());
                List<MetaTagCodeDto> metaTagCodes = eventWorkItemMetaTags.stream().map(
                        eventWorkItemMetaTagsDto -> {
                            // Refactor: remove this multiple rest template call to one single call
                            MetaTagCodeDto metaTagCode = eventsSupport.getMetaTagCodeByUuid(eventWorkItemMetaTagsDto
                                    .getMetaTagCodeUuid());
                            if (StringUtils.equals(metaTagCode.getMetaTag().getDataType(), META_TEXT_DATA_TYPE)) {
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
                if (CollectionUtils.isNotEmpty(metaTagCodes)) {
                    List<MetaTagCodeDto> failureCodes = metaTagCodes.stream().filter(metaTagCodeDto -> StringUtils.equalsIgnoreCase(
                            metaTagCodeDto.getMetaTag().getMetaName(), FAILURE_CODES)).toList();

                    MetaTagCodeDto failureCode = failureCodes.stream().findFirst().orElse(null);
                    MetaTagCodeDto parentCode = (failureCode != null)
                            ? eventsSupport.getMetaTagCodeById(failureCode.getParentUuid())
                            : null;

                    alertsAsyncService.sendMail(eventUnitIdDto, metaTagCodes, failureCode, parentCode,
                            metaTextMap, fleetDescriptions, notificationTriggerType);
                } else {
                    alertsAsyncService.sendMail(eventUnitIdDto, metaTagCodes, null, null, metaTextMap, fleetDescriptions, notificationTriggerType);
                }
            }
        }
    }
}
