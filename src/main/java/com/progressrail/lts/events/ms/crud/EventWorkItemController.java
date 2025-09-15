package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.EventWorkItemControllerOperations;
import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.service.EventWorkItemService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(value = {"/eventworkitem", "/noAuth/eventworkitem"})
public class EventWorkItemController implements EventWorkItemControllerOperations {

    private final EventWorkItemService eventWorkItemService;

    @Autowired
    public EventWorkItemController(@NonNull final EventWorkItemService eventWorkItemService) {
        this.eventWorkItemService = eventWorkItemService;
    }

    @Override
    public List<EventWorkItemDto> getAll() {
        return this.eventWorkItemService.getAll();
    }

    @Override
    public ResponseEntity<EventWorkItemDto> getByUuid(@PathVariable final String uuid) {
        EventWorkItemDto eventWorkItemDto = EventWorkItemDto.builder().build();
        try {
            eventWorkItemDto = this.eventWorkItemService.getByUuid(uuid);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventWorkItemDto);
        }

        return ResponseEntity.ok(eventWorkItemDto);
    }

    @PostMapping("/create")
    public ResponseEntity<EventWorkItemDto> create(@RequestBody EventWorkItemDto eventWorkItemDto) {
        return ResponseEntity.ok(this.eventWorkItemService.createEventWorkItem(eventWorkItemDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<EventWorkItemDto> updateByUuid(@PathVariable final String uuid, @RequestBody EventWorkItemDto eventWorkItemDto) {
        return ResponseEntity.ok(this.eventWorkItemService.updateByUuid(uuid, eventWorkItemDto));
    }

    @PutMapping("/updateEventWorkItem")
    public ResponseEntity<EventWorkItemDto> updateEventWorkItem(@RequestBody EventWorkItemDto eventWorkItemDto,
                                                                @RequestParam("meta_tag_code_uuid") String metaTagCodeUuid,
                                                                @RequestParam("meta_tag_text") String metaTagText,
                                                                @RequestParam("updatedBy") String updatedBy) {
        return ResponseEntity.ok(this.eventWorkItemService.updateEventWorkItem(eventWorkItemDto, metaTagCodeUuid, metaTagText, updatedBy));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<EventWorkItemDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.eventWorkItemService.deleteByUuid(uuid));
    }

    @GetMapping("/event/{uuid}")
    public ResponseEntity<List<EventWorkItemDto>> getByEventUuid(@PathVariable final UUID uuid) {
        return ResponseEntity.ok(this.eventWorkItemService.getAllEventWorkItemsForEvent(uuid));
    }

    @GetMapping("/shopping/{shoppingEventUuid}")
    public List<EventWorkItemDto> getEventWokItemsByShoppingEventUuid(@PathVariable UUID shoppingEventUuid) {
        return this.eventWorkItemService.getEventsByShoppingEventUid(shoppingEventUuid);
    }

    @GetMapping("/shopping/unitId/{unitId}")
    public List<EventWorkItemDto> getEventWorkItemsByUnitId(@PathVariable String unitId) {
        return this.eventWorkItemService.getEventsByShoppingEventUid(unitId);
    }

    /* Remove
    @PutMapping("/createWorkItemForShopUnit")
    public ResponseEntity<List<EventWorkItemDto>> createWorkItemForShopUnit(@RequestParam("asset_uid") String assetUid,
                                                                            @RequestParam("event_uid") String eventUid,
                                                                            @RequestParam("work_item_type_uid") String workItemTypeUid){
        List<EventWorkItemDto> eventWorkItemDtoList = this.eventWorkItemService.createWorkItemForShopUnit(assetUid, eventUid, workItemTypeUid);

        return ResponseEntity.ok(eventWorkItemDtoList);
    }*/

    @GetMapping("/eventWorkItemUid/{eventWorkItemUid}")
    public ResponseEntity<EventWorkItemDto> getEventWorkItemByEventWorkItemUid(@PathVariable final Long eventWorkItemUid) {
        return ResponseEntity.ok(this.eventWorkItemService.getEventWorkItemByEventWorkItemUid(eventWorkItemUid));
    }

    @PutMapping("/editWorkItemForShopUnit")
    public ResponseEntity<EventWorkItemDto> editWorkItemForShopUnit(@RequestBody UpdateEventWorkItemShopDto updateEventWorkItemShopDto) {
        return ResponseEntity.ok(this.eventWorkItemService.editWorkItemForShopUnit(updateEventWorkItemShopDto));
    }

    @PutMapping("/editWorkItemForShopUnit/v2")
    public ResponseEntity<EventWorkItemDto> editWorkItemForShopUnitV2(@RequestBody UpdateEventWorkItemShopDtoV2 updateEventWorkItemShopDto){
        return ResponseEntity.ok(this.eventWorkItemService.editWorkItemForShopUnitV2(updateEventWorkItemShopDto));
    }

    @GetMapping("/shopping/getEventWorkItemAndMetaTags/{shoppingEventUuid}")
    public List<EventWorkItemAndMetaTagsDto> getEventWokItemMetaTagCodeByShoppingEventUuid(@PathVariable UUID shoppingEventUuid) {
        return this.eventWorkItemService.getEventWorkItemAndMetaTagsByShoppingEvent(shoppingEventUuid);
    }

    @GetMapping("/workItem/partsAndCommentsMetaTagCodes")
    public ResponseEntity<PartsCommentsMetaTagCodesDto> getAllPartsCommentsMetaTagCodes(@RequestParam("eventWorkItemUid") Long eventWorkItemUid,
                                                                                        @RequestParam("workItemTypeParams") String[] workItemTypeParams,
                                                                                        @RequestParam("workItemTypeUuid") UUID workItemTypeUuid) {

        return new ResponseEntity<>(eventWorkItemService.getAllPartsCommentsMetaTagCodes(eventWorkItemUid, workItemTypeParams, workItemTypeUuid), HttpStatus.OK);
    }

    @PutMapping("/linkingWorkItems")
    public void linkingWorkItems(@RequestBody Set<UUID> eventWorkItemUuids, @RequestParam String lastUpdatedBy) {
        this.eventWorkItemService.linkingWorkItems(eventWorkItemUuids, lastUpdatedBy);
    }

    @PutMapping("/unLinkingWorkItems")
    public void unlinkingWorkItems(@RequestBody Set<UUID> eventWorkItemUuids, @RequestParam String lastUpdatedBy) {
        this.eventWorkItemService.unLinkingWorkItems(eventWorkItemUuids, lastUpdatedBy);
    }

    @GetMapping("/workItemsHierarchy/{shoppingEventUuid}")
    public List<EventWorkItemHierarchyDTO> getEventWorkItemHierarchyByShoppingEventUuid(@PathVariable UUID shoppingEventUuid) {
        return this.eventWorkItemService.getEventWorkItemHierarchyByShoppingEventUuid(shoppingEventUuid);
    }

    @GetMapping("/checkAllCreateCodesSaved")
    public Boolean checkAllCreateMetaTagCodesSavedForWorkItemType(@RequestParam Long eventWorkItemUid, @RequestParam UUID workItemTypeUuid, @RequestParam String assetUuid) {
        return this.eventWorkItemService.checkAllCreateMetaTagCodesSavedForWorkItemType(eventWorkItemUid, workItemTypeUuid, assetUuid);
    }

    @GetMapping("/shopping/workItems/{shoppingEventUuid}")
    public List<EventWorkItemDto> getAllWorkItemsAttachedToShopping(@PathVariable UUID shoppingEventUuid) {
        return this.eventWorkItemService.getAllWorkItemsAttachedToShopping(shoppingEventUuid);
    }
}