package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventCommentsDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventComments;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.EVENT_WORK_ITEM_NOT_AVAILABLE;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.SVC_LTS_EVENTS;

@Component
public class EventCommentsSupport {

    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private EventWorkItemSupport eventWorkItemSupport;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    /**
     * Map EventComments to EventCommentsDto
     *
     * @param eventComments EventComments
     * @return EventCommentsDto
     */
    public EventCommentsDto mapEventCommentsToEventCommentsDto(EventComments eventComments) {
        EventCommentsDto eventCommentsDto = EventCommentsDto.builder().build();
        if(Objects.nonNull(eventComments.getUuid())) {
            eventCommentsDto.setUuid(eventsUtils.getStringFromUuid(eventComments.getUuid()));
        }
        if(Objects.nonNull(eventComments.getEventWorkItem())) {
            eventCommentsDto.setEventWorkItem(eventWorkItemSupport.mapEventWorkItemToEventWorkItemDto(eventComments.getEventWorkItem()));
        }
        eventCommentsDto.setCommentDate(eventComments.getCommentDate());
        eventCommentsDto.setCommentText(eventComments.getCommentText());
        eventCommentsDto.setCommentType(eventComments.getCommentType());
        eventCommentsDto.setStatus(eventComments.getStatus());
        eventCommentsDto.setIsDeleted(eventComments.getDeleted());
        eventCommentsDto.setCreatedBy(eventComments.getCreatedBy());
        eventCommentsDto.setLastUpdatedBy(eventComments.getLastUpdatedBy());
        eventCommentsDto.setCreatedDate(eventComments.getCreatedDate());
        eventCommentsDto.setLastUpdatedDate(eventComments.getLastUpdatedDate());

        return eventCommentsDto;
    }

    public EventComments mapEventCommentsForTurnoverComments(EventComments eventComments, EventWorkItem eventWorkItem) {
        EventComments newEventComments = new EventComments();
        newEventComments.setEventWorkItem(eventWorkItem);
        newEventComments.setCommentDate(eventComments.getCommentDate());
        newEventComments.setCommentText(eventComments.getCommentText());
        newEventComments.setCommentType(eventComments.getCommentType());
        newEventComments.setStatus(eventComments.getStatus());
        newEventComments.setDeleted(eventComments.getDeleted());
        newEventComments.setCreatedBy(StringUtils.isNotBlank(eventComments.getCreatedBy())?eventComments.getCreatedBy():SVC_LTS_EVENTS);
        newEventComments.setLastUpdatedBy(eventComments.getLastUpdatedBy());
        newEventComments.setCreatedDate(eventComments.getCreatedDate());
        newEventComments.setLastUpdatedDate(eventComments.getLastUpdatedDate());

        return newEventComments;
    }

    public EventComments mapEventCommentsDtoToEventComments(EventCommentsDto eventCommentsDto) {
        EventComments eventComments = new EventComments();
        eventComments.setEventWorkItem(validateAndGetEventWorkItem(eventCommentsDto));
        eventComments.setCommentDate(eventCommentsDto.getCommentDate());
        eventComments.setCommentText(eventCommentsDto.getCommentText());
        eventComments.setCommentType(eventCommentsDto.getCommentType());
        eventComments.setStatus(StatusList.Active.name());
        eventComments.setDeleted(eventCommentsDto.getIsDeleted());
        eventComments.setCreatedBy(StringUtils.isNotBlank(eventCommentsDto.getCreatedBy())?eventCommentsDto.getCreatedBy():SVC_LTS_EVENTS);
        eventComments.setLastUpdatedBy(eventCommentsDto.getLastUpdatedBy());
        return eventComments;
    }

    public void mapEventCommentsDtoToEventComments(EventComments eventComments, EventCommentsDto eventCommentsDto) {
        eventComments.setEventWorkItem(validateAndGetEventWorkItem(eventCommentsDto));
        eventComments.setCommentDate(eventCommentsDto.getCommentDate());
        eventComments.setCommentText(eventCommentsDto.getCommentText());
        eventComments.setCommentType(eventCommentsDto.getCommentType());
        eventComments.setDeleted(eventCommentsDto.getIsDeleted());
        eventComments.setCreatedBy(StringUtils.isNotBlank(eventCommentsDto.getCreatedBy())?eventCommentsDto.getCreatedBy():SVC_LTS_EVENTS);
        eventComments.setLastUpdatedBy(eventCommentsDto.getLastUpdatedBy());
    }

    public EventWorkItem validateAndGetEventWorkItem(EventCommentsDto eventCommentsDto) {
        if (Objects.nonNull(eventCommentsDto.getEventWorkItem())) {
            EventWorkItem eventWorkItem = eventWorkItemRepository.findByUuid(eventsUtils.getUuidFromString(eventCommentsDto.getEventWorkItem().getUuid()));
            if(Objects.nonNull(eventWorkItem)) {
                return eventWorkItem;
            }
            throw new ResourceNotFoundException(String.format(EVENT_WORK_ITEM_NOT_AVAILABLE, eventCommentsDto.getEventWorkItem().getUuid()));
        }
        return null;
    }

    public EventComments buildEventComment(String commentString, EventWorkItem eventWorkItem) {
        EventComments eventComment = new EventComments();

        eventComment.setCommentDate(eventWorkItem.getCreatedDate());
        eventComment.setCommentText(commentString);
        eventComment.setCommentType("Import from excel");
        eventComment.setEventWorkItem(eventWorkItem);
        eventComment.setStatus(StatusList.Active.name());

        eventComment.setCreatedBy(eventWorkItem.getLastUpdatedBy());
        eventComment.setDeleted(false);
        eventComment.setCreatedDate(eventWorkItem.getLastUpdatedDate());
        eventComment.setLastUpdatedBy(eventWorkItem.getLastUpdatedBy());
        eventComment.setLastUpdatedDate(eventWorkItem.getLastUpdatedDate());

        eventComment.setStatus(StatusList.Active.name());

        return eventComment;
    }
}
