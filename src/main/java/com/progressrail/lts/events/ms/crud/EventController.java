package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.alerts.common.dto.AlertsMappings;
import com.progressrail.lts.events.common.api.EventControllerOperations;
import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.service.EventService;
import com.progressrail.lts.events.ms.support.SortingOrder;
import lombok.NonNull;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.ParseException;
import java.util.*;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.EVENT_DATE;

@RestController
@RequestMapping(value = {"/event", "/noAuth/event"})
public class EventController implements EventControllerOperations {

    private final EventService eventService;

    @Autowired
    public EventController(@NonNull final EventService eventService) {
        this.eventService = eventService;
    }

    @Override
    public List<EventDto> getAll() {

        List<EventDto> eventDtoList = this.eventService.getAll();

        return eventDtoList;
    }

    @Override
    public ResponseEntity<EventDto> getByUuid(@PathVariable final String uuid) {

        EventDto eventDto = EventDto.builder().build();
        try {
            eventDto = this.eventService.getByUuid(uuid);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(eventDto);
        }

        return ResponseEntity.ok(eventDto);
    }

    @PostMapping("/create")
    public ResponseEntity<EventDto> create(@RequestBody EventDto eventDto) {

        EventDto event = this.eventService.createEvent(eventDto);

        return ResponseEntity.ok(event);
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<EventDto> updateByUuid(@PathVariable final String uuid, @RequestBody EventDto eventDto) {

        EventDto updatedEvent = this.eventService.updateByUuid(uuid, eventDto);

        return ResponseEntity.ok(updatedEvent);
    }

    @PutMapping("/close/{uuid}")
    public ResponseEntity<EventDto> closeEvent(@PathVariable final String uuid, @RequestBody EventDto eventDto) {

        EventDto closedEvent = this.eventService.closeEvent(uuid, eventDto);

        return ResponseEntity.ok(closedEvent);
    }
/* Remove

    @PutMapping("/updateEvent")
    public ResponseEntity<EventDto> updateEvent(@RequestBody EventDto eventDto) {

        EventDto updatedEvent = this.eventService.updateEvent(eventDto);

        return ResponseEntity.ok(updatedEvent);
    }
*/

    @DeleteMapping("/{uuid}")
    public ResponseEntity<EventDto> deleteByUuid(@PathVariable final String uuid) {

        EventDto eventDto = this.eventService.deleteByUuid(uuid);

        return ResponseEntity.ok(eventDto);
    }

    @PostMapping("/asset")
    public Page<EventUnitIdDto> getAllEventsAndUnitInfoByAssetAndDateAndEventType(@RequestBody AssetEventsDto assetEventsDto,
                                                                                 @RequestParam Integer page,
                                                                                 @RequestParam Integer size,
                                                                                  @RequestParam(required = false) String sortingOrder,
                                                                                  @RequestParam(required = false) String[] statuses) {
        Pageable pageable = null;
        if (StringUtils.isBlank(sortingOrder) || StringUtils.equalsIgnoreCase(sortingOrder, SortingOrder.ASC.name())) {
            pageable = PageRequest.of(page, size, Sort.by(EVENT_DATE).ascending());
        } else {
            pageable = PageRequest.of(page, size, Sort.by(EVENT_DATE).descending());
        }
        return this.eventService.getAllEventsByUserAndAssetAndEventType(assetEventsDto, pageable, statuses);
    }

    @GetMapping("/shoppingEventInformation")
    public ShoppingEventInformationDto getShoppingEventInformation(@RequestParam("unitId") String unitId) {

        ShoppingEventInformationDto shoppingEventInformation = this.eventService.getShoppingEventInformation(unitId);

        return shoppingEventInformation;
    }

    @GetMapping("/shoppingEvents/closeOutLocation/{closeOutLocationUuid}")
    public Set<EventDto> getShoppingEventsForCloseOutLocation(@PathVariable UUID closeOutLocationUuid) {

        Set<EventDto> shoppingEventsByCloseOutLocation = this.eventService.getShoppingEventsByCloseOutLocation(closeOutLocationUuid);

        return shoppingEventsByCloseOutLocation;
    }

    @GetMapping("/releasedEvents/closeOutLocation/{closeOutLocationUuid}")
    public Set<EventDto> getReleasedEventsForCloseOutLocation(@PathVariable UUID closeOutLocationUuid) {

        Set<EventDto> shoppingEventsByCloseOutLocation = this.eventService.getReleasedEventsByCloseOutLocation(closeOutLocationUuid);

        return shoppingEventsByCloseOutLocation;
    }

    @GetMapping("/turnOver/closeOutLocation/{closeOutLocationUuid}/{releasedFlag}")
    public Set<TurnOverReportDto> getTurnOverReportForReleasedEventsByCloseOutLocation(@PathVariable UUID closeOutLocationUuid, @PathVariable boolean releasedFlag) {

        Set<TurnOverReportDto> turnOverReportDtoSet = this.eventService.getTurnOverReportForReleasedEventsByCloseOutLocation(closeOutLocationUuid, releasedFlag);

        return turnOverReportDtoSet;
    }

    @PostMapping("/addUnitToShopLocation")
    public List<EventDto> addUnitToShopLocation(@RequestBody UnitToShopLocationDto unitToShopLocationDto) {

        List<EventDto> eventDtos = this.eventService.addUnitToShopLocation(unitToShopLocationDto, false);

        return eventDtos;
    }

    @PostMapping("/createEventByModifications")
    public ResponseEntity<HttpStatus> createEventByModifications(@RequestBody ModificationAssetDto modificationAssetDto) {

        this.eventService.createEventByModifications(modificationAssetDto);

        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping("/updateEventByModification")
    public List<EventDto> updateEventByModification(@RequestParam("modification_id") String modificationId) {
        List<EventDto> eventDtoList = this.eventService.updateEventByModification(modificationId);

        return eventDtoList;
    }

    @PostMapping("/removeEventForModifications")
    public List<EventDto> removeEventForModification(@RequestBody ModificationAssetDto modificationAssetDto) {

        List<EventDto> eventByModifications = this.eventService.removeEventForModification(modificationAssetDto);

        return eventByModifications;
    }

    @PostMapping("/getEventsByModification")
    public ResponseEntity<Page<EventUnitIdDto>> getEventsByModification(@RequestParam Integer page,
                                                                        @RequestParam Integer size,
                                                                        @RequestBody AssetEventsDto assetEventsDto) {

        Page<EventUnitIdDto> eventsByModification = this.eventService.getEventsByModification(page, size, assetEventsDto);

        return ResponseEntity.ok(eventsByModification);
    }

    @GetMapping("/getUnitsShopped")
    public ResponseEntity<List<EventDto>> getUnitsShopped(@RequestParam("asset_uuid") String assetUuid) {
        List<EventDto> unitsShopped = this.eventService.getUnitsShopped(assetUuid);
        return ResponseEntity.ok(unitsShopped);
    }

    @PostMapping("/releaseUnitFromShopLocation")
    public ResponseEntity<EventDto> releaseUnitFromShopLocation(@RequestBody ReleaseEventDto releaseEventDto) {

        EventDto eventDtos = this.eventService.releaseUnitFromShopLocation(releaseEventDto);

        return ResponseEntity.ok(eventDtos);
    }

    @PutMapping("/update")
    public ResponseEntity<EventDto> eventUpdate(@RequestBody EventDto eventDto, @RequestParam("closeOutFlag") boolean closeOutFlag) {

        EventDto event = this.eventService.eventUpdate(eventDto, closeOutFlag);

        return ResponseEntity.ok(event);
    }

    @PostMapping("/createWorkItemForShopUnit")
    public ResponseEntity<List<EventWorkItemDto>> createWorkItemForShopUnit(@RequestParam("asset_uid") String assetUid,
                                                                            @RequestParam("event_uid") String eventUid,
                                                                            @RequestParam("work_item_type_uid") String workItemTypeUid,
                                                                            @RequestBody EventDto eventDto){
        List<EventWorkItemDto> eventWorkItemDtoList = this.eventService.createWorkItemForShopUnit(assetUid, eventUid, workItemTypeUid, eventDto);

        return ResponseEntity.ok(eventWorkItemDtoList);
    }

    @GetMapping("/getEventForShopUnit")
    public ResponseEntity<List<EventDto>> getEventForShopUnit(@RequestParam("asset_uid") String assetUId,
                                                              @RequestParam("unit_id") String unitId,
                                                              @RequestParam("work_item_type_uid") String workItemTypeUId){
        List<EventDto> eventWorkItemDtoList = this.eventService.getEventForShopUnit(assetUId, unitId, workItemTypeUId);
        return ResponseEntity.ok(eventWorkItemDtoList);
    }

    @PutMapping("/updateWorkItemForShopUnit/{shoppingEventUuid}/{workItemTypeUuid}")
    public ResponseEntity<List<EventWorkItemDto>> updateWorkItemForShopUnit(@RequestBody List<EventDto> eventDtoList, @PathVariable UUID shoppingEventUuid, @PathVariable UUID workItemTypeUuid){
        List<EventWorkItemDto> eventWorkItemDtoList = this.eventService.updateWorkItemForShopUnit(eventDtoList, shoppingEventUuid, workItemTypeUuid);
        return ResponseEntity.ok(eventWorkItemDtoList);
    }

    @GetMapping("/modification/assets/{modificationUuid}")
    public ResponseEntity<Set<UUID>> getModificationAssets(@PathVariable String modificationUuid) {
        Set<UUID> assets = this.eventService.getAssetUuidsByModification(modificationUuid);
        return ResponseEntity.ok(assets);
    }

    @GetMapping("/alerts/{eventUuid}")
    public ResponseEntity<AlertsMappings> prepareAlertsMappings(@PathVariable final String eventUuid) {
        return ResponseEntity.ok(this.eventService.prepareAlertsMapping(eventUuid));
    }

    @PostMapping("/morningReportFleet")
    public ResponseEntity<MorningReportResponseDto> getAllEventsAndUnitInfoByAssetAndDateAndEventType(@RequestBody MorningReportRequestDto morningReportRequestDto, @RequestParam String fleetUuid) {

        return ResponseEntity.ok(this.eventService.getAllEventsByUserAndFleetDescription(morningReportRequestDto, fleetUuid));

    }

    @PostMapping("/morningReportShop")
    public ResponseEntity<MorningReportShopResponseDto> generateMorningReportShop(@RequestBody MorningReportShopRequestDto morningReportShopRequestDto) {

        return ResponseEntity.ok(this.eventService.generateMorningReportShop(morningReportShopRequestDto));

    }

    @GetMapping("/dsfEvents/closeOutLocation/{closeOutLocationUuid}")
    public Set<EventDto> getDsfEventsForCloseOutLocation(@PathVariable UUID closeOutLocationUuid) {

        Set<EventDto> dsfEventsByCloseOutLocation = this.eventService.getDsfEventsByCloseOutLocation(closeOutLocationUuid);

        return dsfEventsByCloseOutLocation;
    }

    @GetMapping("/getDSFUnits")
    public ResponseEntity<Set<EventDto>> getDSFUnits(@RequestParam("asset_uuid") String assetUuid) {
        Set<EventDto> dsfUnits = this.eventService.getDSFUnits(assetUuid);
        return ResponseEntity.ok(dsfUnits);
    }

    @PostMapping("/transferUnitToShopLocation")
    public List<EventDto> transferUnitToShopLocation(@RequestBody UnitToShopLocationDto unitToShopLocationDto) {

        List<EventDto> eventDtos = this.eventService.addUnitToShopLocation(unitToShopLocationDto, true);

        return eventDtos;
    }

    @PostMapping("/excelFileUpload")
    public ResponseEntity<EventsImportRecordsDto> importExcel(@RequestParam MultipartFile multipartFile) throws IOException, ParseException {
        return new ResponseEntity<>(eventService.importExcelFile(multipartFile), HttpStatus.OK);
    }

    @PostMapping(value = "/bnsfImport")
    public ResponseEntity<EventsImportRecordsDto> convertFromExcelToJson(@RequestParam("dataFile") MultipartFile dataFile) throws IOException {

        return new ResponseEntity<>(eventService.importBnsfExcelFile(dataFile), HttpStatus.OK);
    }
    @PostMapping(value = "/upImport")
    public ResponseEntity<EventsImportRecordsDto> convertUpFileFromExcelToJson(@RequestParam("dataFile") MultipartFile dataFile) throws IOException {

        return new ResponseEntity<>(eventService.importUpExcelFile(dataFile), HttpStatus.OK);
    }

    @PostMapping(value = "/cpkcImport/create")
    public ResponseEntity<EventsImportRecordsDto> cpkcImportExcelToJsonCreate(@RequestParam("dataFile") MultipartFile dataFile) throws IOException {

        return new ResponseEntity<>(eventService.iW29ImportExcelFile(dataFile), HttpStatus.OK);
    }

    @PostMapping(value = "/cpkcImport/update")
    public ResponseEntity<EventsImportRecordsDto> cpkcImportExcelToJsonUpdate(@RequestParam("dataFile") MultipartFile dataFile) throws IOException {

        return new ResponseEntity<>(eventService.iW69ImportExcelFile(dataFile), HttpStatus.OK);
    }

    @DeleteMapping(value = "/incorrect/shopping")
    public ResponseEntity<HttpStatus>  incorrectShopping(@RequestParam("uuid") UUID shoppingEventUuid, @RequestParam("deletedBy") String deletedBy) {
        eventService.incorrectShoppingHandling(shoppingEventUuid, deletedBy);

        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping(value = "/deleteEvent")
    public ResponseEntity<HttpStatus> deleteEvent(@RequestParam("uuid") UUID eventUuid, @RequestParam("deletedBy") String deletedBy) {
        eventService.deleteEvent(eventUuid, deletedBy);

        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/event-history")
    public Page<EventUnitIdDto> getAllShoppingAndNonShoppingEvents(@RequestBody AssetEventsDto assetEventsDto,
                                                                  @RequestParam Integer page,
                                                                  @RequestParam Integer size,
                                                                  @RequestParam(required = false) String sortingOrder,
                                                                  @RequestParam(required = false) String[] statuses) {
        Pageable pageable = null;
        if (StringUtils.isBlank(sortingOrder) || StringUtils.equalsIgnoreCase(sortingOrder, SortingOrder.ASC.name())) {
            pageable = PageRequest.of(page, size, Sort.by(EVENT_DATE).ascending());
        } else {
            pageable = PageRequest.of(page, size, Sort.by(EVENT_DATE).descending());
        }
        return this.eventService.getAllShoppingAndNonShoppingEvents(assetEventsDto, pageable, statuses);
    }

    @GetMapping("/event-history/{eventWorkItemUid}")
    public List<EventWorkItemDto> getAllNonShoppingEventWorkItemsByShoppingEvent(@PathVariable Long eventWorkItemUid) {
        return this.eventService.getAllNonShoppingEventWorkItemsByShoppingEvent(eventWorkItemUid);
    }

    @PostMapping("/rollStatus")
    public ResponseEntity<Map<String, String>> rollStatus(@RequestBody UnitToShopLocationDto unitToShopLocationDto) {
        this.eventService.rollStatus(unitToShopLocationDto);
        return new ResponseEntity<>(Collections.singletonMap("status", "SUCCESS"), HttpStatus.OK);
    }
    @PostMapping("/event-history-v1")
    public Page<EventHistoryDto> getEventHistory(
            @RequestBody AssetEventsDto assetEventsDto,
            @RequestParam Integer page,
            @RequestParam Integer size,
            @RequestParam(required = false) String sortingOrder,
            @RequestParam(required = false) String[] statuses) {

        boolean isDescending = StringUtils.isBlank(sortingOrder)
                || SortingOrder.DESC.name().equalsIgnoreCase(sortingOrder);

        Pageable pageable = PageRequest.of(page, size);

        return eventService.getEventHistory(assetEventsDto, statuses, pageable, isDescending);
    }

    @GetMapping("/isEligibleForRollStatus")
    public ResponseEntity<Map<String, Boolean>> isEligibleForRollStatus(@RequestParam UUID eventUuid) {
        boolean status = eventService.isEligibleForRollStatus(eventUuid);
        return new ResponseEntity<>(Collections.singletonMap("status", status), HttpStatus.OK);
    }

    @PostMapping("/event-history-new-v1")
    public Page<EventHistoryDto> getEventHistoryNew(
            @RequestBody AssetEventsDto assetEventsDto,
            @RequestParam Integer page,
            @RequestParam Integer size,
            @RequestParam(required = false) String sortingOrder,
            @RequestParam(required = false) String[] statuses) {

        boolean isDescending = StringUtils.isBlank(sortingOrder)
                || SortingOrder.DESC.name().equalsIgnoreCase(sortingOrder);

        Pageable pageable = PageRequest.of(page, size);

        return eventService.getEventHistoryNew(assetEventsDto, statuses, pageable, isDescending);
    }
}