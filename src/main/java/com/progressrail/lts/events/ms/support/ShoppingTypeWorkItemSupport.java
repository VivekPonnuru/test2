package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.ShoppingTypeWorkItemDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.ShoppingTypeWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.repository.ShoppingTypeRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ShoppingTypeWorkItemSupport {
    @Autowired
    private ShoppingTypeSupport shoppingTypeSupport;
    @Autowired
    private ShoppingTypeRepository shoppingTypeRepository;
    @Autowired
    private EventsUtils eventsUtils;

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;

    public ShoppingTypeWorkItemDto mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(ShoppingTypeWorkItem shoppingTypeWorkItem) {
        ShoppingTypeWorkItemDto shoppingTypeWorkItemDto = ShoppingTypeWorkItemDto.builder().build();
        shoppingTypeWorkItemDto.setUuid(eventsUtils.getStringFromUuid(shoppingTypeWorkItem.getUuid()));
        if(Objects.nonNull(shoppingTypeWorkItem.getShoppingType())) {
            shoppingTypeWorkItemDto.setShoppingType(shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingTypeWorkItem.getShoppingType()));
        }
        if(Objects.nonNull(shoppingTypeWorkItem.getWorkItemType())) {
            shoppingTypeWorkItemDto.setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(shoppingTypeWorkItem.getWorkItemType()));
        }
        shoppingTypeWorkItemDto.setWorkItemDescription(shoppingTypeWorkItem.getWorkItemDescription());
        shoppingTypeWorkItemDto.setFleetUuid(eventsUtils.getStringFromUuid(shoppingTypeWorkItem.getFleetUuid()));
        shoppingTypeWorkItemDto.setDisplayOrder(shoppingTypeWorkItem.getDisplayOrder());
        shoppingTypeWorkItemDto.setReferenceUid(eventsUtils.getStringFromUuid(shoppingTypeWorkItem.getReferenceId()));
        shoppingTypeWorkItemDto.setStatus(shoppingTypeWorkItem.getStatus());
        shoppingTypeWorkItemDto.setIsDeleted(shoppingTypeWorkItem.getDeleted());
        shoppingTypeWorkItemDto.setCreatedBy(shoppingTypeWorkItem.getCreatedBy());
        shoppingTypeWorkItemDto.setLastUpdatedBy(shoppingTypeWorkItem.getLastUpdatedBy());
        shoppingTypeWorkItemDto.setCreatedDate(shoppingTypeWorkItem.getCreatedDate());
        shoppingTypeWorkItemDto.setLastUpdatedDate(shoppingTypeWorkItem.getLastUpdatedDate());

        return shoppingTypeWorkItemDto;
    }

    public ShoppingTypeWorkItem mapShoppingTypeWorkItemDtoToShoppingTypeWorkItem(ShoppingTypeWorkItemDto shoppingTypeWorkItemDto) {
        ShoppingTypeWorkItem shoppingTypeWorkItem = new ShoppingTypeWorkItem();
        if(Objects.nonNull(shoppingTypeWorkItemDto.getShoppingType())) {
            shoppingTypeWorkItem.setShoppingType(shoppingTypeRepository.findByUuid(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getShoppingType().getUuid())));
        }
        if(Objects.nonNull(shoppingTypeWorkItemDto.getWorkItemType())) {
            shoppingTypeWorkItem.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getWorkItemType().getUuid())));
        }
        shoppingTypeWorkItem.setWorkItemDescription(shoppingTypeWorkItemDto.getWorkItemDescription());
        shoppingTypeWorkItem.setFleetUuid(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getFleetUuid()));
        shoppingTypeWorkItem.setDisplayOrder(shoppingTypeWorkItemDto.getDisplayOrder());
        shoppingTypeWorkItem.setReferenceId(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getReferenceUid()));
        shoppingTypeWorkItem.setStatus(StatusList.Active.name());
        shoppingTypeWorkItem.setDeleted(shoppingTypeWorkItemDto.getIsDeleted());
        shoppingTypeWorkItem.setCreatedBy(shoppingTypeWorkItemDto.getCreatedBy());
        shoppingTypeWorkItem.setLastUpdatedBy(shoppingTypeWorkItemDto.getLastUpdatedBy());

        return shoppingTypeWorkItem;
    }

    public void mapShoppingTypeWorkItemDtoToShoppingTypeWorkItem(ShoppingTypeWorkItem shoppingTypeWorkItem, ShoppingTypeWorkItemDto shoppingTypeWorkItemDto) {
        if(Objects.nonNull(shoppingTypeWorkItemDto.getShoppingType())) {
            shoppingTypeWorkItem.setShoppingType(shoppingTypeRepository.findByUuid(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getShoppingType().getUuid())));
        }
        if(Objects.nonNull(shoppingTypeWorkItemDto.getWorkItemType())) {
            shoppingTypeWorkItem.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getWorkItemType().getUuid())));
        }
        shoppingTypeWorkItem.setWorkItemDescription(shoppingTypeWorkItemDto.getWorkItemDescription());
        shoppingTypeWorkItem.setFleetUuid(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getFleetUuid()));
        shoppingTypeWorkItem.setDisplayOrder(shoppingTypeWorkItemDto.getDisplayOrder());
        shoppingTypeWorkItem.setReferenceId(eventsUtils.getUuidFromString(shoppingTypeWorkItemDto.getReferenceUid()));
        shoppingTypeWorkItem.setDeleted(shoppingTypeWorkItemDto.getIsDeleted());
        shoppingTypeWorkItem.setCreatedBy(shoppingTypeWorkItemDto.getCreatedBy());
        shoppingTypeWorkItem.setLastUpdatedBy(shoppingTypeWorkItemDto.getLastUpdatedBy());
    }

}
