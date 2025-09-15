package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.EventPartsControllerOperations;
import com.progressrail.lts.events.common.dto.EventPartsDto;
import com.progressrail.lts.events.ms.crud.service.EventPartsService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = {"/eventparts", "/noAuth/eventparts"})
public class EventPartsController implements EventPartsControllerOperations {

    private final EventPartsService eventPartsService;


    @Autowired
    public EventPartsController(@NonNull final EventPartsService eventPartsService) {
        this.eventPartsService = eventPartsService;
    }

    @PostMapping("/create")
    public ResponseEntity<EventPartsDto> create(@RequestBody EventPartsDto eventPartsDto) {
        return ResponseEntity.ok(this.eventPartsService.createEventParts(eventPartsDto));
    }

    @PostMapping("/create/list")
    public ResponseEntity<List<EventPartsDto>> createList(@RequestBody List<EventPartsDto> eventPartsDtoList) {
        return ResponseEntity.ok(this.eventPartsService.createEventPartsList(eventPartsDtoList));
    }

    @GetMapping("/getByEventUuid")
    public ResponseEntity<List<EventPartsDto>> getEventPartsByEventWorkItemUuid(@RequestParam("eventWorkItemUuid") String eventWorkItemUuid) {
        return ResponseEntity.ok(this.eventPartsService.getEventPartsByEventWorkItemUuid(eventWorkItemUuid));
    }

    @PutMapping("/update/{uuid}")
    public ResponseEntity<EventPartsDto> updateByUuid(@PathVariable String uuid, @RequestBody EventPartsDto eventPartsDto) {
        return ResponseEntity.ok(this.eventPartsService.updateByUuid(uuid, eventPartsDto));
    }

    @Override
    public List<EventPartsDto> getAll() {
        return this.eventPartsService.getAll();
    }

    @Override
    public ResponseEntity<EventPartsDto> getByUuid(@PathVariable final String uuid) {
        EventPartsDto eventPartsDto = EventPartsDto.builder().build();
        try {
            eventPartsDto = this.eventPartsService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventPartsDto);
        }

        return ResponseEntity.ok(eventPartsDto);
    }
}
