package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.alerts.common.dto.AlertSendEmailRequestDto;
import com.progressrail.lts.alerts.common.dto.AlertSytemFieldsEnum;
import com.progressrail.lts.events.common.dto.EventUnitIdDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventComments;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventParts;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventCommentsRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventPartsRepository;
import com.progressrail.lts.events.ms.support.*;
import com.progressrail.lts.masterdata.common.dto.MetaTagCodeDto;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AlertsAsyncService {

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private EventCommentsRepository eventCommentsRepository;

    @Autowired
    private EventPartsRepository eventPartsRepository;

    @Autowired
    private EventPartsSupport eventPartsSupport;

    @Autowired
    private EventCommentsSupport eventCommentsSupport;

    @Async
    public void sendMail(EventUnitIdDto eventUnitIdDto, List<MetaTagCodeDto> metaTagCodes, MetaTagCodeDto failureCode,
                         MetaTagCodeDto parentCode, Map<String, String> metaTextMap, List<String> fleetDescriptions, String notificationTriggerType) {

        AlertSendEmailRequestDto alertSendEmailRequestDto = new AlertSendEmailRequestDto();
        Map<AlertSytemFieldsEnum, List<String>> map = new HashMap<>();
        map.put(AlertSytemFieldsEnum.EventType, List.of(eventUnitIdDto.getEvent().getEventType().getEventTypeCode()));
        map.put(AlertSytemFieldsEnum.Asset, List.of(eventUnitIdDto.getUnitInfo().getUnitId()));
        map.put(AlertSytemFieldsEnum.Organisation, List.of(eventUnitIdDto.getUnitInfo().getOrganization()));
        map.put(AlertSytemFieldsEnum.Fleet, fleetDescriptions);


        /* TODO: Need to add for other fields
        map.put(AlertSytemFieldsEnum.location, eventUnitIdDto.getEvent().getEventType().getUuid());
        map.put(AlertSytemFieldsEnum.codes, eventUnitIdDto.getEvent().getEventType().getUuid());
        map.put(AlertSytemFieldsEnum.modification_number, eventUnitIdDto.getEvent().getEventType().getUuid());*/

        alertSendEmailRequestDto.setMetaTagCodeDtoList(metaTagCodes);
        alertSendEmailRequestDto.setParentCode(parentCode);
        alertSendEmailRequestDto.setFailureCode(failureCode);
        alertSendEmailRequestDto.setEventUnitIdDto(eventUnitIdDto);
        alertSendEmailRequestDto.setFieldsMap(map);
        alertSendEmailRequestDto.setMetaTextMap(metaTextMap);
        alertSendEmailRequestDto.setNotificationTriggerType(notificationTriggerType);

        // comments and parts
        LinkedList<EventComments> eventComments = eventCommentsRepository.findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsOrderByLastUpdatedDateDesc(
                eventUnitIdDto.getEvent().getEventWorkItemUid(), StatusList.Active.name());
        LinkedList<EventParts> eventPartsList = eventPartsRepository.findByEventWorkItem_EventWorkItemIdEqualsAndStatusEqualsOrderByLastUpdatedDateDesc(
                eventUnitIdDto.getEvent().getEventWorkItemUid(), StatusList.Active.name());

        if(CollectionUtils.isNotEmpty(eventComments)) {
            alertSendEmailRequestDto.setEventCommentsDtoList(eventComments.stream().map(eventComment -> eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventComment))
                    .collect(Collectors.toCollection(LinkedList::new)));
        }
        if(CollectionUtils.isNotEmpty(eventPartsList)) {
            alertSendEmailRequestDto.setEventPartsDtoList(eventPartsList.stream().map(eventParts -> eventPartsSupport.mapEventPartsToEventPartsDto(eventParts))
                    .collect(Collectors.toCollection(LinkedList::new)));
        }

        eventsSupport.sendAlertMail(alertSendEmailRequestDto);
    }
}
