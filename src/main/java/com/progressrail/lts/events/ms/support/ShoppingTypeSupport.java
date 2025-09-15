package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.ShoppingTypeDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.ShoppingType;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventTypeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ShoppingTypeSupport {

    @Autowired
    private EventTypeSupport eventTypeSupport;

    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private EventTypeRepository eventTypeRepository;

    /**
     * Map ShoppingType to ShoppingTypeDto
     *
     * @param shoppingType ShoppingType
     * @return ShoppingTypeDto
     */
    public ShoppingTypeDto mapShoppingTypeToShoppingTypeDto(ShoppingType shoppingType) {
        ShoppingTypeDto shoppingTypeDto = ShoppingTypeDto.builder().build();
        if (Objects.nonNull(shoppingType.getShoppingTypeId())) {
            shoppingTypeDto.setShoppingTypeId(shoppingType.getShoppingTypeId());
        }
        shoppingTypeDto.setUuid(eventsUtils.getStringFromUuid(shoppingType.getUuid()));
        if (Objects.nonNull(shoppingType.getEventType())) {
            shoppingTypeDto.setEventType(eventTypeSupport.mapEventTypeToEventTypeDto(shoppingType.getEventType()));
        }
        shoppingTypeDto.setShoppingTypeCode(shoppingType.getShoppingTypeCode());
        shoppingTypeDto.setShoppingTypeDescription(shoppingType.getShoppingTypeDescription());
        shoppingTypeDto.setShopLocationUuid(String.valueOf(shoppingType.getShopLocationUuid()));
        shoppingTypeDto.setIsPrimary(shoppingType.getIsPrimary());
        shoppingTypeDto.setMaintenance(shoppingType.getMaintenance());
        shoppingTypeDto.setStatus(shoppingType.getStatus());
        shoppingTypeDto.setIsDeleted(shoppingType.getDeleted());
        shoppingTypeDto.setCreatedBy(shoppingType.getCreatedBy());
        shoppingTypeDto.setLastUpdatedBy(shoppingType.getLastUpdatedBy());
        shoppingTypeDto.setCreatedDate(shoppingType.getCreatedDate());
        shoppingTypeDto.setLastUpdatedDate(shoppingType.getLastUpdatedDate());

        return shoppingTypeDto;
    }

    public ShoppingType mapShoppingTypeDtoToShoppingType(ShoppingTypeDto shoppingTypeDto) {
        ShoppingType shoppingType = new ShoppingType();
        if(Objects.nonNull(shoppingTypeDto.getEventType())) {
            shoppingType.setEventType(eventTypeRepository.findByUuid(eventsUtils.getUuidFromString(shoppingTypeDto.getEventType().getUuid())));
        }
        shoppingType.setShoppingTypeCode(shoppingTypeDto.getShoppingTypeCode());
        shoppingType.setShoppingTypeDescription(shoppingTypeDto.getShoppingTypeDescription());
        shoppingType.setShopLocationUuid(eventsUtils.getUuidFromString(shoppingTypeDto.getShopLocationUuid()));
        shoppingType.setIsPrimary(shoppingTypeDto.getIsPrimary());
        shoppingType.setMaintenance(shoppingTypeDto.getMaintenance());
        shoppingType.setStatus(StatusList.Active.name());
        shoppingType.setDeleted(shoppingTypeDto.getIsDeleted());
        shoppingType.setCreatedBy(shoppingTypeDto.getCreatedBy());
        shoppingType.setLastUpdatedBy(shoppingTypeDto.getLastUpdatedBy());

        return shoppingType;
    }

    public void mapShoppingTypeDtoToShoppingType(ShoppingType shoppingType, ShoppingTypeDto shoppingTypeDto) {
        if(Objects.nonNull(shoppingTypeDto.getEventType())) {
            shoppingType.setEventType(eventTypeRepository.findByUuid(eventsUtils.getUuidFromString(shoppingTypeDto.getEventType().getUuid())));
        }
        shoppingType.setShoppingTypeCode(shoppingTypeDto.getShoppingTypeCode());
        shoppingType.setShoppingTypeDescription(shoppingTypeDto.getShoppingTypeDescription());
        shoppingType.setShopLocationUuid(eventsUtils.getUuidFromString(shoppingTypeDto.getShopLocationUuid()));
        shoppingType.setIsPrimary(shoppingTypeDto.getIsPrimary());
        shoppingType.setMaintenance(shoppingTypeDto.getMaintenance());
        shoppingType.setDeleted(shoppingTypeDto.getIsDeleted());
        shoppingType.setCreatedBy(shoppingTypeDto.getCreatedBy());
        shoppingType.setLastUpdatedBy(shoppingTypeDto.getLastUpdatedBy());
    }
}
