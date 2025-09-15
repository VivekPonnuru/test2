package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.EventTypeControllerOperations;
import com.progressrail.lts.events.common.dto.EventTypeDto;
import com.progressrail.lts.events.common.dto.EventTypeMasterDto;
import com.progressrail.lts.events.ms.crud.service.EventTypeService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = {"/eventtype", "/noAuth/eventtype"})
public class EventTypeController implements EventTypeControllerOperations {

    private final EventTypeService eventTypeService;

    @Autowired
    public EventTypeController(@NonNull final EventTypeService eventTypeService) {
        this.eventTypeService = eventTypeService;
    }

    @Override
    public List<EventTypeDto> getAll() {
        return this.eventTypeService.getAll();
    }

    @GetMapping("/getAllEventTypes")
    public ResponseEntity<Page<EventTypeDto>> getAllEventTypes(@RequestParam(required = false) String searchTerm,
                                                                                  @RequestParam Integer page,
                                                                                  @RequestParam Integer size,
                                                               @RequestParam(required = false) List<UUID> workItemTypeUuids) {
        return ResponseEntity.ok(eventTypeService.getAllEventTypes(searchTerm, page, size, workItemTypeUuids));
    }

    @Override
    public ResponseEntity<EventTypeDto> getByUuid(@PathVariable final String uuid) {
        EventTypeDto eventTypeDto = EventTypeDto.builder().build();
        try {
            eventTypeDto = this.eventTypeService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventTypeDto);
        }

        return ResponseEntity.ok(eventTypeDto);
    }

    @PostMapping("/create")
    public ResponseEntity<EventTypeDto> create(@RequestBody EventTypeDto eventTypeDto) {
        return ResponseEntity.ok(this.eventTypeService.createEventType(eventTypeDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<EventTypeDto> updateByUuid(@PathVariable final String uuid, @RequestBody EventTypeDto eventTypeDto) {
        return ResponseEntity.ok(this.eventTypeService.updateByUuid(uuid, eventTypeDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<EventTypeDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.eventTypeService.deleteByUuid(uuid));
    }

    @GetMapping("/getAllBySelectableAndStatus")
    public ResponseEntity<List<EventTypeDto>> getEventTypeBySelectableAndStatus(){
        return ResponseEntity.ok(this.eventTypeService.getEventTypeBySelectableAndStatus());
    }

    @GetMapping("/systemFields")
    public List<EventTypeDto> getAllEvenTypesOnSearch(@RequestParam(required = false) String searchTerm){
        return this.eventTypeService.getAllEventTypesOnSearch(searchTerm);
    }

    @PostMapping("/create-event-type")
    public ResponseEntity<EventTypeMasterDto> createEventTypeMaster(@RequestBody EventTypeMasterDto eventTypeMasterDto) {
        return ResponseEntity.ok(eventTypeService.createEventTypeMaster(eventTypeMasterDto));
    }

    @PutMapping("/update-event-type/{uuid}")
    public ResponseEntity<EventTypeMasterDto> updateEventTypeMaster(@PathVariable final String uuid, @RequestBody EventTypeMasterDto eventTypeMasterDto) {
        return ResponseEntity.ok(eventTypeService.updateEventTypeMaster(uuid, eventTypeMasterDto));
    }

    @GetMapping("/get-event-type/{uuid}")
    public ResponseEntity<EventTypeMasterDto> getEventTypeMasterByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(eventTypeService.getEventTypeMasterByUuid(uuid));
    }

    @DeleteMapping("/delete-event-type/{uuid}")
    public ResponseEntity<Void> deleteEventTypeMasterByUuid(@PathVariable final String uuid) {
        eventTypeService.deleteEventTypeMasterByUuid(uuid);
        return ResponseEntity.noContent().build();
    }
}