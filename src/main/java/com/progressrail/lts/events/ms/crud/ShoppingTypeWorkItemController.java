package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.ShoppingTypeWorkItemControllerOperations;
import com.progressrail.lts.events.common.dto.ModificationShoppingTypeDto;
import com.progressrail.lts.events.common.dto.ShopCountResponseDto;
import com.progressrail.lts.events.common.dto.ShoppingTypeWorkItemDto;
import com.progressrail.lts.events.ms.crud.service.ShoppingTypeWorkItemService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping(value = {"/shoppingtypeworkitem", "/noAuth/shoppingtypeworkitem"})
public class ShoppingTypeWorkItemController implements ShoppingTypeWorkItemControllerOperations {

    private final ShoppingTypeWorkItemService shoppingTypeWorkItemService;

    @Autowired
    public ShoppingTypeWorkItemController(@NonNull final ShoppingTypeWorkItemService shoppingTypeWorkItemService) {
        this.shoppingTypeWorkItemService = shoppingTypeWorkItemService;
    }

    @Override
    public List<ShoppingTypeWorkItemDto> getAll() {
        return this.shoppingTypeWorkItemService.getAll();
    }

    @GetMapping("/getAllShoppingTypeWorkItem")
    public ResponseEntity<Page<ShoppingTypeWorkItemDto>> getAllShoppingTypeWorkItem(@RequestParam(required = false) String searchTerm,
                                                                     @RequestParam Integer page,
                                                                     @RequestParam Integer size, @RequestParam(required = false) List<UUID> workItemTypeUuids) {
        return ResponseEntity.ok(shoppingTypeWorkItemService.getAllShoppingTypeWorkItem(searchTerm, page, size, workItemTypeUuids));
    }
    @Override
    public ResponseEntity<ShoppingTypeWorkItemDto> getByUuid(@PathVariable final String uuid) {
        ShoppingTypeWorkItemDto shoppingTypeWorkItemDto = ShoppingTypeWorkItemDto.builder().build();
        try {
            shoppingTypeWorkItemDto = this.shoppingTypeWorkItemService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(shoppingTypeWorkItemDto);
        }

        return ResponseEntity.ok(shoppingTypeWorkItemDto);
    }

    @PostMapping("/create")
    public ResponseEntity<ShoppingTypeWorkItemDto> create(@RequestBody ShoppingTypeWorkItemDto shoppingTypeWorkItemDto) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.createShoppingTypeWorkItem(shoppingTypeWorkItemDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<ShoppingTypeWorkItemDto> updateByUuid(@PathVariable final String uuid, @RequestBody ShoppingTypeWorkItemDto shoppingTypeWorkItemDto) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.updateByUuid(uuid, shoppingTypeWorkItemDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<ShoppingTypeWorkItemDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.deleteByUuid(uuid));
    }

    @PutMapping("/updateByShoppingType")
    public ResponseEntity<List<ShoppingTypeWorkItemDto>> updateByShoppingType(@RequestBody ModificationShoppingTypeDto modificationShoppingType) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.updateByShoppingType(modificationShoppingType));
    }

    @GetMapping("/getShoppingTypeWorkItemByModification")
    public ResponseEntity<List<ShoppingTypeWorkItemDto>> getShoppingTypeWorkItemByModification(
            @RequestParam(name = "modification_uuid") String modificationUuid) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.getShoppingTypeWorkItemByModification(modificationUuid));
    }

    @GetMapping("/shop/count")
    public ResponseEntity<List<ShopCountResponseDto>> getShopCountForShopLocation(
            @RequestParam(name = "shop_location_uuid") UUID shopLoctionUuid) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.getShopCountWithShopLocation(shopLoctionUuid));
    }

    @GetMapping("/shops/count")
    public ResponseEntity<Map<UUID, List<ShopCountResponseDto>>> getShopCountForShopLocation(
            @RequestParam(name = "shop_location_uuids") List<UUID> shopLocationUuids) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.getShopCountWithShopLocations(shopLocationUuids));
    }

    @PostMapping("/createByShoppingType")
    public ResponseEntity<List<ShoppingTypeWorkItemDto>> createByShoppingType(@RequestBody ModificationShoppingTypeDto modificationShoppingType) {
        return ResponseEntity.ok(this.shoppingTypeWorkItemService.createByShoppingType(modificationShoppingType));
    }

}