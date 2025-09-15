package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import lombok.Data;

@Data
public class EventRelease {
    private EventWorkItem oldEventWorkItem;

    private EventWorkItem newEventWorkItem;

    private Event event;
}
