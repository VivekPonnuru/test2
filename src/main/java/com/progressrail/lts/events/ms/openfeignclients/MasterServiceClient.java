package com.progressrail.lts.events.ms.openfeignclients;

import com.progressrail.lts.events.common.dto.AssetEventsDto;
import com.progressrail.lts.events.common.dto.EventDto;
import com.progressrail.lts.events.common.dto.EventUnitIdDto;
import com.progressrail.lts.events.common.dto.EventWorkItemMetaTagsDto;
import com.progressrail.lts.masterdata.common.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@FeignClient(name = "master-service", url = "${lts.svc.url.base.masterdata}")
public interface MasterServiceClient {

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.getbydescription}")
    ResponseEntity<List<MetaTagCodeDto>> getByDescription(@RequestParam("description") String description,
                                          @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.assets.user}{userId}")
    Set<AssetOwnerDto> fetchAssetOwnersBySearchItemForEventList(@PathVariable final String userId,
                                                                @RequestParam final String searchItem,
                                                                @RequestHeader("Authorization") String bearerToken);

    @PostMapping("${lts.svc.url.endpoint.masterdata.assets.getAssetOwners}")
    Set<AssetOwnerDto> fetchAssetOwnersBySearchItem(@RequestBody AssetEventsDto assetEventsDto,
                                                    @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.assets.getAssetOwnerByFleets}{userId}")
    Set<AssetOwnerDto> fetchAssetOwnersByFleetDescription(@PathVariable final String userId,
                                                          @RequestParam final String fleetDescription,
                                                          @RequestHeader("Authorization") String bearerToken);
    @GetMapping("${lts.svc.url.endpoint.masterdata.assets.unitid}{unitId}")
    UUID getAssetUuidByUnitId(@PathVariable final String unitId,
                              @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.shopLocation.getByLocationUuid}{uuid}")
    ResponseEntity<ShopLocationDto> getByUuid(@PathVariable final String uuid,
                                              @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.shopLocation.getByLocationUuid}")
    ResponseEntity<List<ShopLocationDto>> getAllShopLocations(@RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.assets.fleetAssets}{assetUuid}")
    ResponseEntity<List<FleetAssetDto>> fetchFleetAssetsByAssetUuid(@PathVariable final String assetUuid,
                                                                    @RequestHeader("Authorization") String bearerToken);

    @PostMapping("${lts.svc.url.endpoint.masterdata.assets.assetUuids}")
    Set<AssetOwnerDto> fetchAssetOwnersByAssetUuids(@RequestBody final Set<UUID> assetUuids,
                                                    @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.metaShortName}")
    Set<MetaTagCodeDto> getAllMetaTagCodesByMetaTagShortName(@RequestParam("metaShortNames") List<String> metaShortNames,
                                                             @RequestHeader("Authorization") String bearerToken);

    @PostMapping("${lts.svc.url.endpoint.masterdata.shopLocationsMap}")
    LinkedHashMap<String, String> getShopLocationNamesMap(@RequestBody final Set<UUID> shopLocationUuids,
                                                          @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.uuid}{uuid}")
    MetaTagCodeDto getMetaDataByUuid(@PathVariable final String uuid, @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.id}{id}")
    MetaTagCodeDto getMetaTagCodeById(@PathVariable final Long id, @RequestHeader("Authorization") String bearerToken);

    @PostMapping("${lts.svc.url.endpoint.masterdata.assets.eventUnitIds}")
    List<EventUnitIdDto> getEventUnitIdsWithEvents(@RequestBody final Set<EventDto> eventDtoSet, @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.uuid}")
    List<MetaTagCodeDto> getAllMetaTagCodes(@RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagmaster.metaTagCodesByGroup}{groupName}")
    List<UUID> getMetaTAgCodeUuidsByGroup(@PathVariable String groupName, @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.assets.unitMap}")
    Map<String, UUID> getUnitAssetUuidMap(@RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.assets.getAssetOwnersByFleet}")
    Set<AssetOwnerDto> getAssetOwnersByFleetUuids(@RequestParam final Set<UUID> fleetUuids,
                                                    @RequestHeader("Authorization") String bearerToken);

    @PostMapping("${lts.svc.url.endpoint.masterdata.assets.assetLookUpV2_1}")
    Set<AssetOwnerSummary> assetLookUpV2_1(@RequestParam final String searchItem, @RequestBody
    final Set<UUID> fleetUuids, @RequestParam final boolean assetFlag,
                                           @RequestHeader("Authorization") String bearerToken);

    @PostMapping("${lts.svc.url.endpoint.masterdata.metatagcode.fetchAll_Selected_MetaTagCodes_For_EventWorkItem}")
    List<SelectedMetaTagCodesResponseDto> fetchAllSelectedMetaTagCodesForEventWorkItem(@RequestBody List<EventWorkItemMetaTagsDto> eventWorkItemMetaTagsDtoList,
                                                                     @RequestParam Set<String> workItemTypeValues,
                                                                     @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.get_MetaTagCodes_For_WorkItemTypes}")
    Map<String, Set<UUID>> getMetaTagCodesForWorkItemTypes(@RequestParam final List<String> workItemTypeUuids, @RequestParam final String workItemTypeParameter,
                                                             @RequestHeader("Authorization") String bearerToken);

    @GetMapping("${lts.svc.url.endpoint.masterdata.metatagcode.check_All_MetaTagCodes_Created_For_WorkItemType}")
    Boolean checkAllCreateMetaTagCodesSavedForWorkItemType(@RequestParam Set<UUID> metaTagCodeUuids, @RequestParam Set<String> workItemTypeValues,
                                                           @RequestParam String assetUuid, @RequestHeader("Authorization") String bearerToken);
}
