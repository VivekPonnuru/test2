package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.EventTypeParametersControllerOperations;
import com.progressrail.lts.events.common.dto.EventTypeParametersDto;
import com.progressrail.lts.events.common.dto.ModificationTypeDto;
import com.progressrail.lts.events.ms.crud.service.EventTypeParametersService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = {"/eventtypeparameters", "/noAuth/eventtypeparameters"})
public class EventTypeParametersController implements EventTypeParametersControllerOperations {

    private final EventTypeParametersService eventTypeParametersService;

    @Autowired
    public EventTypeParametersController(@NonNull final EventTypeParametersService eventTypeParametersService) {
        this.eventTypeParametersService = eventTypeParametersService;
    }

    @Override
    public List<EventTypeParametersDto> getAll() {
        return this.eventTypeParametersService.getAll();
    }

    @GetMapping("/getAllEventTypeParameters")
    public ResponseEntity<Page<EventTypeParametersDto>> getAllEventTypeParameters(@RequestParam(required = false) String searchTerm,
                                                                             @RequestParam Integer page,
                                                                             @RequestParam Integer size) {
        return ResponseEntity.ok(eventTypeParametersService.getAllEventTypeParameters(searchTerm, page, size));
    }

    @Override
    public ResponseEntity<EventTypeParametersDto> getByUuid(@PathVariable final String uuid) {
        EventTypeParametersDto eventTypeParametersDto = EventTypeParametersDto.builder().build();
        try {
            eventTypeParametersDto = this.eventTypeParametersService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventTypeParametersDto);
        }

        return ResponseEntity.ok(eventTypeParametersDto);
    }

    @PostMapping("/create")
    public ResponseEntity<EventTypeParametersDto> create(@RequestBody EventTypeParametersDto eventTypeParametersDto) {
        return ResponseEntity.ok(this.eventTypeParametersService.createEventTypeParameters(eventTypeParametersDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<EventTypeParametersDto> updateByUuid(@PathVariable final String uuid, @RequestBody EventTypeParametersDto eventTypeParametersDto) {
        return ResponseEntity.ok(this.eventTypeParametersService.updateByUuid(uuid, eventTypeParametersDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<EventTypeParametersDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.eventTypeParametersService.deleteByUuid(uuid));
    }

    @GetMapping("/get-color-codes")
    public ResponseEntity<List<EventTypeParametersDto>> getEventTypeParametersForColorCodes() {
        return ResponseEntity.ok(this.eventTypeParametersService.getEventTypeParametersForColorCodes());
    }

}