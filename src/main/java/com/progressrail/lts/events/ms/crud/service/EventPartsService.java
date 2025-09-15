package com.progressrail.lts.events.ms.crud.service;


import com.progressrail.lts.alerts.common.dto.NotificationTriggerType;
import com.progressrail.lts.events.common.dto.EventPartsDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventParts;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventPartsRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.EventPartsSupport;
import com.progressrail.lts.events.ms.support.EventSupport;
import com.progressrail.lts.events.ms.support.AlertUtils;
import com.progressrail.lts.events.ms.support.StatusList;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;


@Service
public class EventPartsService {
    @Autowired
    private EventPartsRepository eventPartsRepository;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private AlertUtils alertUtils;

    @Autowired
    private EventPartsSupport eventPartsSupport;

    public List<EventPartsDto> getAll() {
        List<EventPartsDto> eventPartsDtos = new ArrayList<>();
        eventPartsRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> eventPartsDtos.add(eventPartsSupport.mapEventPartsToEventPartsDto(x)));

        return eventPartsDtos;
    }

    public EventPartsDto getByUuid(@NonNull final String uuid) {
        EventParts eventParts = eventPartsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if(Objects.nonNull(eventParts)) {
            return eventPartsSupport.mapEventPartsToEventPartsDto(eventParts);
        }
        throw new ResourceNotFoundException(String.format(EVENT_PART_NOT_AVAILABLE, uuid));
    }

    /**
     * Creating the event parts
     *
     * @param eventPartsDto EventPartsDto
     * @return EventPartsDto
     */
    public EventPartsDto createEventParts(final EventPartsDto eventPartsDto) {

        EventParts eventParts = eventPartsRepository.save(eventPartsSupport.mapEventPartsDtoToEventParts(eventPartsDto));
        EventPartsDto createdEventParts = eventPartsSupport.mapEventPartsToEventPartsDto(eventParts);
        createdEventParts.setUuid(String.valueOf(eventParts.getUuid()));

        return createdEventParts;
    }

    /**
     * Creating multiple event parts
     *
     * @param eventPartsDtoList List of EventPartsDto
     * @return List<EventPartsDto>
     */
    public List<EventPartsDto> createEventPartsList(final List<EventPartsDto> eventPartsDtoList) {

        List<EventPartsDto> createdEventParts = new ArrayList<>();
        if (CollectionUtils.isNotEmpty(eventPartsDtoList)) {
            Iterable<EventParts> eventParts = eventPartsRepository.saveAll(
                    eventPartsDtoList.stream().map(eventPartsDto -> eventPartsSupport.mapEventPartsDtoToEventParts(
                            eventPartsDto)).collect(Collectors.toList()));
            eventParts.forEach(eventPart -> createdEventParts.add(eventPartsSupport.mapEventPartsToEventPartsDto(eventPart)));

            // Send Email or Web notifications
            EventWorkItem eventWorkItem = eventPartsSupport.validateAndGetEventWorkItem(eventPartsDtoList.stream().findFirst().get());
            alertUtils.sendAlert(eventSupport.mapEventToEventDto(eventWorkItem.getEvent()), NotificationTriggerType.CREATE_AND_UPDATE.getKey());

            return createdEventParts;
        }

        throw new ResourceNotFoundException(EVENT_PARTS_LIST_SHOULD_NOT_BE_EMPTY);

    }

    /**
     * Get EventParts by EventWorkItemUuid
     *
     * @param eventWorkItemUuid EventWorkItemUuid
     * @return List of EventPartsDto
     */
    public List<EventPartsDto> getEventPartsByEventWorkItemUuid(String eventWorkItemUuid) {
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(eventWorkItemUuid));
        if(Objects.nonNull(eventWorkItem)) {
            List<EventParts> eventPartsList = eventPartsRepository.findByEventWorkItem(eventWorkItem);
            if(CollectionUtils.isNotEmpty(eventPartsList)) {
                return eventPartsList.stream().map(eventParts -> eventPartsSupport.mapEventPartsToEventPartsDto(eventParts))
                        .collect(Collectors.toList());
            }
            return Collections.emptyList();
        }
        throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_AVAILABLE, eventWorkItemUuid));
    }

    public EventPartsDto updateByUuid(@NonNull final String uuid, EventPartsDto eventPartsDto) {
        EventParts eventParts = eventPartsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventPartsSupport.mapEventPartsDtoToEventParts(eventParts, eventPartsDto);

        // Send Email or Web notifications
        EventWorkItem eventWorkItem = eventPartsSupport.validateAndGetEventWorkItem(eventPartsDto);
        EventParts savedEventParts = eventPartsRepository.save(eventParts);
        alertUtils.sendAlert(eventSupport.mapEventToEventDto(eventWorkItem.getEvent()), NotificationTriggerType.CREATE_AND_UPDATE.getKey());

        return eventPartsSupport.mapEventPartsToEventPartsDto(savedEventParts);
    }
}
