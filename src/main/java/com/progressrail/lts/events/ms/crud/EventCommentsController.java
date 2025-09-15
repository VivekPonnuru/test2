package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.EventCommentsControllerOperations;
import com.progressrail.lts.events.common.dto.EventCommentsDto;
import com.progressrail.lts.events.ms.crud.service.EventCommentsService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = {"/eventcomments", "/noAuth/eventcomments"})
public class EventCommentsController implements EventCommentsControllerOperations {

    private final EventCommentsService eventCommentsService;

    @Autowired
    public EventCommentsController(@NonNull final EventCommentsService eventCommentsService) {
        this.eventCommentsService = eventCommentsService;
    }

    @Override
    public List<EventCommentsDto> getAll() {
        return this.eventCommentsService.getAll();
    }

    @Override
    public ResponseEntity<EventCommentsDto> getByUuid(@PathVariable final String uuid) {
        EventCommentsDto eventCommentsDto = EventCommentsDto.builder().build();
        try {
            eventCommentsDto = this.eventCommentsService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventCommentsDto);
        }

        return ResponseEntity.ok(eventCommentsDto);
    }

    @PostMapping("/create")
    public ResponseEntity<EventCommentsDto> create(@RequestBody EventCommentsDto eventCommentsDto) {
        return ResponseEntity.ok(this.eventCommentsService.createEventComments(eventCommentsDto, true));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<EventCommentsDto> updateByUuid(@PathVariable final String uuid, @RequestBody EventCommentsDto eventCommentsDto) {
        return ResponseEntity.ok(this.eventCommentsService.updateByUuid(uuid, eventCommentsDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<EventCommentsDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.eventCommentsService.deleteByUuid(uuid));
    }

    @GetMapping("/getByEventWorkItemUuid")
    public ResponseEntity<List<EventCommentsDto>> getEventCommentsByEventUuid(@RequestParam("event_workitem_uuid") String eventWorkItemUuid) {
        return ResponseEntity.ok(this.eventCommentsService.getEventCommentsByEventWorkItem(eventWorkItemUuid));
    }

    @GetMapping("/getTurnoverComment")
    public ResponseEntity<EventCommentsDto> getTurnoverCommentByEventUuid(@RequestParam("event_uuid") String eventUuid) {
        return ResponseEntity.ok(this.eventCommentsService.getTurnoverEventComment(eventUuid));
    }

    @PostMapping("/createTurnoverComment")
    public ResponseEntity<EventCommentsDto> createTurnoverComment(@RequestBody EventCommentsDto eventCommentsDto) {
        return ResponseEntity.ok(this.eventCommentsService.createTurnoverComments(eventCommentsDto));
    }

}