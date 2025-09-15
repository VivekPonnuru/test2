package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.ShoppingTypeControllerOperations;
import com.progressrail.lts.events.common.dto.ShoppingTypeDto;
import com.progressrail.lts.events.common.dto.ShoppingTypeResponseDto;
import com.progressrail.lts.events.ms.crud.service.ShoppingTypeService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(value = {"/shoppingtype", "/noAuth/shoppingtype"})
public class ShoppingTypeController implements ShoppingTypeControllerOperations {

    private final ShoppingTypeService shoppingTypeService;

    @Autowired
    public ShoppingTypeController(@NonNull final ShoppingTypeService shoppingTypeService) {
        this.shoppingTypeService = shoppingTypeService;
    }

    @Override
    public List<ShoppingTypeDto> getAll() {
        return this.shoppingTypeService.getAll();
    }

    @Override
    public ResponseEntity<ShoppingTypeDto> getByUuid(@PathVariable final String uuid) {
        ShoppingTypeDto shoppingTypeDto = ShoppingTypeDto.builder().build();
        try {
            shoppingTypeDto = this.shoppingTypeService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(shoppingTypeDto);
        }

        return ResponseEntity.ok(shoppingTypeDto);
    }

    @GetMapping("/getAllShoppingType")
    public ResponseEntity<Page<ShoppingTypeDto>> getAllShoppingTypes(@RequestParam(required = false) String searchTerm,
                                                                             @RequestParam Integer page,
                                                                             @RequestParam Integer size,
                                                                     @RequestParam(required = false) List<UUID> shopLocationUuids) {
        return ResponseEntity.ok(shoppingTypeService.getAllShoppingType(searchTerm, page, size, shopLocationUuids));
    }

    @PostMapping("/create")
    public ResponseEntity<ShoppingTypeDto> create(@RequestBody ShoppingTypeDto shoppingTypeDto) {
        return ResponseEntity.ok(this.shoppingTypeService.createShoppingType(shoppingTypeDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<ShoppingTypeDto> updateByUuid(@PathVariable final String uuid, @RequestBody ShoppingTypeDto shoppingTypeDto) {
        return ResponseEntity.ok(this.shoppingTypeService.updateByUuid(uuid, shoppingTypeDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<ShoppingTypeDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.shoppingTypeService.deleteByUuid(uuid));
    }

    @GetMapping("/getShoppingTypeByShopLocation")
    public ResponseEntity<List<ShoppingTypeDto>> getShoppingTypeByShopLocation(@RequestParam("shop_location_uuid") List<String> shopLocationUuids) {
        return ResponseEntity.ok(this.shoppingTypeService.getShoppingTypeByShopLocation(shopLocationUuids));
    }

    @GetMapping("/modification/{modificationUuid}")
    public ResponseEntity<Set<ShoppingTypeDto>> getShoppingTypesByModification(@PathVariable final UUID modificationUuid) {
        return ResponseEntity.ok(this.shoppingTypeService.getShoppingTypesByModification(modificationUuid));
    }

    @GetMapping("/shopLocation/modification")
    public ResponseEntity<List<ShoppingTypeResponseDto>> fetchShoppingTypesWithLocationAndModification(@RequestParam("shop_location_uuid") UUID shopLocationUuid,
                                                                                   @RequestParam("modification_uuid") final UUID modificationUuid) {
        return ResponseEntity.ok(this.shoppingTypeService.markSelectedShoppingTypes(shopLocationUuid, modificationUuid));
    }

    @GetMapping("/shopping/event/{eventUuid}")
    public ResponseEntity<Set<ShoppingTypeDto>> getShoppingTypesByEvent(@PathVariable final UUID eventUuid) {
        return ResponseEntity.ok(this.shoppingTypeService.getShoppingTypesByEvent(eventUuid));
    }
}