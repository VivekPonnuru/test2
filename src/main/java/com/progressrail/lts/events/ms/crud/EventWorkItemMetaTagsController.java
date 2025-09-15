package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.EventWorkItemMetaTagsControllerOperations;
import com.progressrail.lts.events.common.dto.EventWorkItemMetaTagsDto;
import com.progressrail.lts.events.common.dto.TagUnitDto;
import com.progressrail.lts.events.common.dto.WorkItemMetaTagCreatedDto;
import com.progressrail.lts.events.common.dto.WorkStatusUpdateDto;
import com.progressrail.lts.events.ms.crud.service.EventWorkItemMetaTagsService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping(value = {"/eventworkitemmetatags", "/noAuth/eventworkitemmetatags"})
public class EventWorkItemMetaTagsController implements EventWorkItemMetaTagsControllerOperations {

    private final EventWorkItemMetaTagsService eventWorkItemMetaTagsService;

    @Autowired
    public EventWorkItemMetaTagsController(@NonNull final EventWorkItemMetaTagsService eventWorkItemMetaTagsService) {
        this.eventWorkItemMetaTagsService = eventWorkItemMetaTagsService;
    }

    @Override
    public List<EventWorkItemMetaTagsDto> getAll() {
        return this.eventWorkItemMetaTagsService.getAll();
    }

    @Override
    public ResponseEntity<EventWorkItemMetaTagsDto> getByUuid(@PathVariable final String uuid) {
        EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto = EventWorkItemMetaTagsDto.builder().build();
        try {
            eventWorkItemMetaTagsDto = this.eventWorkItemMetaTagsService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventWorkItemMetaTagsDto);
        }

        return ResponseEntity.ok(eventWorkItemMetaTagsDto);
    }

    @PostMapping("/create")
    public ResponseEntity<EventWorkItemMetaTagsDto> create(@RequestBody EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.createEventWorkItemMetaTags(eventWorkItemMetaTagsDto));
    }

    @PostMapping("/create/list")
    public ResponseEntity<List<EventWorkItemMetaTagsDto>> createList(@RequestBody List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.createEventWorkItemMetaTagsList(eventWorkItemMetaTagsDtoList));
    }

    @PostMapping("/tagWorkItem/{eventWorkItemId}/{metaTagCodeUUID}/{checked}/{updatedBy}")
    public ResponseEntity<EventWorkItemMetaTagsDto> tagWorkItem(@PathVariable Long eventWorkItemId,
                                                                @PathVariable String metaTagCodeUUID, @PathVariable Boolean checked, @PathVariable String updatedBy) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.tagWorkItem(eventWorkItemId, metaTagCodeUUID, checked, updatedBy));
    }

    @PostMapping("/resetWorkStatus")
    public ResponseEntity<List<EventWorkItemMetaTagsDto>> resetWorkedStatus(@RequestBody List<WorkStatusUpdateDto> workStatusUpdates) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.resetWorkedStatus(workStatusUpdates));
    }

    @PutMapping("/batchTagWorkItem")
    public ResponseEntity<List<EventWorkItemMetaTagsDto>> batchTagWorkItem(@RequestBody TagUnitDto tagUnitDto) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.batchTagWorkItem(tagUnitDto));
    }

    @PostMapping("/eventWorkItems/metaTagCodes")
    public ResponseEntity<Map<Long, List<WorkItemMetaTagCreatedDto>>> getMetaTagCodesForEventWorkItem(@RequestBody Set<Long> eventWorkItemUids) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.getMetaTagCodesForEventWorkItem(eventWorkItemUids));
    }

    @PostMapping("/prediction/update")
    public ResponseEntity<EventWorkItemMetaTagsDto> addPredictionToEventWorkItem(@RequestParam Long eventWorkItemId,
                                                                                  @RequestParam(required = false) UUID predictionMetaTagCodeUuid,
                                                                                  @RequestParam(required = false) String reason,
                                                                                 @RequestParam(required = false) String updatedBy) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.addPredictionToEventWorkItem(
                eventWorkItemId, predictionMetaTagCodeUuid, reason, updatedBy));
    }

    @PostMapping("/createUpdate")
    public ResponseEntity<EventWorkItemMetaTagsDto> createOrUpdateEventWorkItemMetaTags(@RequestParam boolean createFlag,
                                                                                        @RequestBody EventWorkItemMetaTagsDto eventWorkItemMetaTagsDto) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.createOrUpdateEventWorkItemMetaTags(createFlag, eventWorkItemMetaTagsDto));
    }

    @GetMapping("/eventWorkItem/{eventWorkItemId}")
    public ResponseEntity<List<EventWorkItemMetaTagsDto>> getEventWorkItemTagsByEventWorkItem(@PathVariable Long eventWorkItemId) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.getEventWorkItemMetaTagsByEventWorkItem(eventWorkItemId));
    }

    @GetMapping("/eventWorkItem/v2/{eventWorkItemId}")
    public ResponseEntity<List<EventWorkItemMetaTagsDto>> getEventWorkItemTagsByEventWorkItemV2(@PathVariable Long eventWorkItemId) {
        return ResponseEntity.ok(this.eventWorkItemMetaTagsService.getEventWorkItemMetaTagsByEventWorkItemV2(eventWorkItemId));
    }

}