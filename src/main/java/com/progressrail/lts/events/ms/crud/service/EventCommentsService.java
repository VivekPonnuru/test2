package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.alerts.common.dto.NotificationTriggerType;
import com.progressrail.lts.events.common.dto.EventCommentsDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventComments;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventCommentsRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.*;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;
import static java.util.stream.Collectors.groupingBy;

@Service
public class EventCommentsService {
    @Autowired
    private EventCommentsRepository eventCommentsRepository;
    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private AlertUtils alertUtils;

    @Autowired
    private EventCommentsSupport eventCommentsSupport;

    @Autowired
    private EventWorkItemSupport eventWorkItemSupport;

    public List<EventCommentsDto> getAll() {
        List<EventCommentsDto> eventCommentsDtos = new ArrayList<>();
        eventCommentsRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> eventCommentsDtos.add(eventCommentsSupport.mapEventCommentsToEventCommentsDto(x)));

        return eventCommentsDtos;
    }

    public EventCommentsDto getByUuid(@NonNull final String uuid) {
        EventComments eventComments = eventCommentsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if(Objects.nonNull(eventComments)) {
            return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventComments);
        }
        throw new ResourceNotFoundException(String.format(EVENT_COMMENT_NOT_AVAILABLE, uuid));
    }

    public EventCommentsDto createEventComments(final EventCommentsDto eventCommentsDto, boolean alertFlag) {
        /*EventWorkItem deferredEventWorkItem = isEventWorkItemDeferred(eventSupport.getUuidFromString(eventCommentsDto.getEventWorkItem().getUuid()));
        if(Objects.nonNull(deferredEventWorkItem)) {
            EventWorkItem savedEventWorkItem = eventWorkItemRepository.save(eventWorkItemSupport.mapEventWorkItemForTurnoverComments(deferredEventWorkItem, deferredEventWorkItem.getWorkItemDescription()));
            Map<UUID, List<EventComments>> eventCommentsMap = eventCommentsRepository.findByEventWorkItem_UuidIn(
                    Arrays.asList(deferredEventWorkItem.getUuid())).stream().collect(groupingBy(eventComment ->
                    eventComment.getEventWorkItem().getUuid()));
            cloneEventCommentsForDeferred(deferredEventWorkItem, savedEventWorkItem, eventCommentsMap);
            eventCommentsDto.getEventWorkItem().setUuid(eventSupport.getStringFromUuid(savedEventWorkItem.getUuid()));
            return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventCommentsRepository.save(eventCommentsSupport
                    .mapEventCommentsDtoToEventComments(eventCommentsDto)));
        }*/
        EventComments savedEventComments = eventCommentsRepository.save(eventCommentsSupport
                .mapEventCommentsDtoToEventComments(eventCommentsDto));
        if(alertFlag) {
            // Send Email or Web notifications
            EventWorkItem eventWorkItem = eventCommentsSupport.validateAndGetEventWorkItem(eventCommentsDto);
            alertUtils.sendAlert(eventSupport.mapEventToEventDto(eventWorkItem.getEvent()), NotificationTriggerType.CREATE_AND_UPDATE.getKey());
        }

        return eventCommentsSupport.mapEventCommentsToEventCommentsDto(savedEventComments);
    }

    public void cloneEventCommentsForDeferred(EventWorkItem deferredEventWorkItem, EventWorkItem eventWorkItem, Map<UUID, List<EventComments>> eventCommentsMap) {
        //List<EventComments> eventCommentsList = eventCommentsRepository.findByEventWorkItem(deferredEventWorkItem);
        List<EventComments> eventCommentsList = eventCommentsMap.get(deferredEventWorkItem.getUuid());
        if (CollectionUtils.isNotEmpty(eventCommentsList)) {
            eventCommentsList.forEach(eventComments -> {
                eventCommentsRepository.save(eventCommentsSupport.mapEventCommentsForTurnoverComments(eventComments, eventWorkItem));
            });
        }
    }

    public EventCommentsDto updateByUuid(@NonNull final String uuid, EventCommentsDto eventCommentsDto) {
        EventComments eventComments = eventCommentsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if(Objects.nonNull(eventComments)) {
            eventCommentsSupport.mapEventCommentsDtoToEventComments(eventComments, eventCommentsDto);
            return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventCommentsRepository.save(eventComments));
        }
        throw new ResourceNotFoundException(String.format(EVENT_COMMENT_NOT_AVAILABLE, uuid));
    }

    public EventCommentsDto deleteByUuid(@NonNull final String uuid) {
        EventComments eventComments = eventCommentsRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventComments.setDeleted(true);
        eventComments.setStatus(StatusList.InActive.name());
        return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventCommentsRepository.save(eventComments));
    }

    /**
     * Get EventComments by Event
     *
     * @param eventWorkItemUuid EventWorkItemUUID
     * @return List of EventCommentsDto
     */
    public List<EventCommentsDto> getEventCommentsByEventWorkItem(@NonNull final String eventWorkItemUuid) {
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventSupport.getUuidFromString(eventWorkItemUuid));
        if(Objects.nonNull(eventWorkItem)) {
            List<EventComments> eventCommentsList = eventCommentsRepository.findByEventWorkItem(eventWorkItem);
            if(CollectionUtils.isNotEmpty(eventCommentsList)) {
                return eventCommentsList.stream().map(eventComments -> eventCommentsSupport.mapEventCommentsToEventCommentsDto(
                        eventComments)).collect(Collectors.toList());
            }
            return Collections.emptyList();
        }
        throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_AVAILABLE, eventWorkItemUuid));
    }

    /**
     * Get TurnoverEventComment
     *
     * @param eventUuid Event UUID
     * @return EventCommentsDto
     */
    public EventCommentsDto getTurnoverEventComment(String eventUuid) {
        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(eventUuid));
        if (Objects.nonNull(event)) {
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.searchByByEventAndWorkItemDescriptionLike(event.getEventId(), TURN_OVER_COMMENT);
            if (CollectionUtils.isNotEmpty(eventWorkItems)) {
                // Fetch all eventComments associated with an eventWorkItem orderByLastUpdatedDate
                List<EventComments> eventComments = eventCommentsRepository.findAllByEventWorkItemEqualsOrderByLastUpdatedDate(eventWorkItems.stream().findFirst().get());
                if (CollectionUtils.isNotEmpty(eventComments)) {
                    return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventComments.get(eventComments.size()-1));
                }
                return null;
            }
            return null;
        }
        throw new ResourceNotFoundException(String.format(EVENT_NOT_AVAILABLE, eventUuid));
    }

    public EventCommentsDto createTurnoverComments(final EventCommentsDto eventCommentsDto) {
        Event event = eventRepository.findByUuid(eventSupport.getUuidFromString(eventCommentsDto.getEvent().getUuid()));
        if (Objects.nonNull(event)) {
            List<EventWorkItem> eventWorkItems = eventWorkItemRepository.searchByByEventAndWorkItemDescriptionLike(event.getEventId(), TURN_OVER_COMMENT);
            if (CollectionUtils.isEmpty(eventWorkItems)) {
                EventWorkItem existingEventWorkItem = eventWorkItemRepository.findByEventWorkItemId(event.getEventWorkItemId());
                EventWorkItem savedEventWorkItem = eventWorkItemRepository.save(eventWorkItemSupport.mapEventWorkItemForTurnoverComments(existingEventWorkItem, TURN_OVER_COMMENT));
                eventCommentsDto.getEventWorkItem().setUuid(eventSupport.getStringFromUuid(savedEventWorkItem.getUuid()));
            } else {
                eventCommentsDto.getEventWorkItem().setUuid(eventSupport.getStringFromUuid(eventWorkItems.get(0).getUuid()));
            }
            return eventCommentsSupport.mapEventCommentsToEventCommentsDto(eventCommentsRepository.save(eventCommentsSupport
                    .mapEventCommentsDtoToEventComments(eventCommentsDto)));
        }
        throw new ResourceNotFoundException(String.format(EVENT_NOT_AVAILABLE, eventCommentsDto.getEventWorkItem().getUuid()));
    }

    /**
     * Check if EventWorkItem is DEFERRED
     *
     * @param eventWorkItemUuId UUID
     * @return Boolean - TRUE if EventWorkItem is DEFERRED, FALSE if EventWorkItem is not DEFERRED
     */
    private EventWorkItem isEventWorkItemDeferred(UUID eventWorkItemUuId) {
        EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventWorkItemUuId);
        if(StringUtils.equals(eventWorkItem.getStatus(), StatusList.DEFERRED.name())) {
            return eventWorkItem;
        }
        return null;
    }

}