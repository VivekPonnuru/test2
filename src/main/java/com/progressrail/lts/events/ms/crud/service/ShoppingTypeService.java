package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.ShoppingTypeDto;
import com.progressrail.lts.events.common.dto.ShoppingTypeResponseDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.*;
import com.progressrail.lts.events.ms.crud.jpa.repository.*;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.EventSupport;
import com.progressrail.lts.events.ms.support.EventsSupport;
import com.progressrail.lts.events.ms.support.ShoppingTypeSupport;
import com.progressrail.lts.events.ms.support.StatusList;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.util.*;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.SHOPPING_TYPE_NOT_FOUND;

@Service
public class ShoppingTypeService {

    @Autowired
    private ShoppingTypeRepository shoppingTypeRepository;

    @Autowired
    private ShoppingTypeWorkItemRepository shoppingTypeWorkItemRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private ShoppingTypeSupport shoppingTypeSupport;

    public List<ShoppingTypeDto> getAll() {
        List<ShoppingTypeDto> shoppingTypeDtos = new ArrayList<>();
        shoppingTypeRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> shoppingTypeDtos.add(shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(x)));

        return shoppingTypeDtos;
    }

    public ShoppingTypeDto getByUuid(@NonNull final String uuid) {
        ShoppingType shoppingType = shoppingTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(shoppingType)) {
            ShoppingTypeDto shoppingTypeDto = shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType);
            LinkedHashMap<String, String> shopLocationNamesMap = eventsSupport.getShopLocationNamesMap(Set.of(shoppingType.getShopLocationUuid()));
            shoppingTypeDto.setShopLocationName(shopLocationNamesMap.get(shoppingTypeDto.getShopLocationUuid()));
            return shoppingTypeDto;
        }
        throw new ResourceNotFoundException(String.format(SHOPPING_TYPE_NOT_FOUND, uuid));
    }

    public ShoppingTypeDto createShoppingType(final ShoppingTypeDto shoppingTypeDto) {
        return shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingTypeRepository.save(shoppingTypeSupport.mapShoppingTypeDtoToShoppingType(shoppingTypeDto)));
    }

    public ShoppingTypeDto updateByUuid(@NonNull final String uuid, ShoppingTypeDto shoppingTypeDto) {
        ShoppingType shoppingType = shoppingTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(shoppingType)) {
            shoppingTypeSupport.mapShoppingTypeDtoToShoppingType(shoppingType, shoppingTypeDto);
            ShoppingTypeDto updatedShoppingTypeDto = shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingTypeRepository.save(shoppingType));
            LinkedHashMap<String, String> shopLocationNamesMap = eventsSupport.getShopLocationNamesMap(Set.of(shoppingType.getShopLocationUuid()));
            updatedShoppingTypeDto.setShopLocationName(shopLocationNamesMap.get(shoppingTypeDto.getShopLocationUuid()));
            return updatedShoppingTypeDto;
        }
        throw new ResourceNotFoundException(String.format(SHOPPING_TYPE_NOT_FOUND, uuid));
    }

    public ShoppingTypeDto deleteByUuid(@NonNull final String uuid) {
        ShoppingType shoppingType  = shoppingTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(shoppingType)) {
            shoppingType.setDeleted(true);
            shoppingType.setStatus(StatusList.InActive.name());
            return shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingTypeRepository.save(shoppingType));
        }
        throw new ResourceNotFoundException(String.format(SHOPPING_TYPE_NOT_FOUND, uuid));
    }

    /**
     * Get ShoppingType by ShopLocation
     *
     * @param shopLocationUuids List of ShopLocationUuids
     * @return List of ShoppingTypeDto
     */
    public List<ShoppingTypeDto> getShoppingTypeByShopLocation(List<String> shopLocationUuids) {

        List<UUID> uuidList = shopLocationUuids.stream().map(uuid -> eventSupport.getUuidFromString(uuid)).toList();

        // Fetch ShoppingType by shopLocationUuid
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findByShopLocationUuidIn(uuidList);
        if (CollectionUtils.isNotEmpty(shoppingTypes)) {
            return shoppingTypes.stream().map(shoppingType -> shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    public Set<ShoppingTypeDto> getShoppingTypesByModification(UUID modificationUuid) {


        Set<ShoppingType> shoppingTypes = shoppingTypeWorkItemRepository.findAllByReferenceId(modificationUuid).stream()
                .map(ShoppingTypeWorkItem::getShoppingType).collect(Collectors.toSet());

        Set<ShoppingTypeDto> shoppingTypeDtos = shoppingTypes.stream().map(shoppingType ->
                shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType)).collect(Collectors.toSet());

        return shoppingTypeDtos;
    }

    public List<ShoppingTypeResponseDto> markSelectedShoppingTypes(UUID shopLocationUuid, UUID modificationUuid) {

        Set<ShoppingType> selectedShoppingTypes = shoppingTypeWorkItemRepository.findAllByReferenceIdAndShoppingType_ShopLocationUuid(modificationUuid, shopLocationUuid).stream()
                .map(ShoppingTypeWorkItem::getShoppingType).collect(Collectors.toSet());

        List<ShoppingTypeResponseDto> shoppingTypeList = new ArrayList<>();
        // Fetch ShoppingType by shopLocationUuid
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findByShopLocationUuid(shopLocationUuid);
        if (CollectionUtils.isNotEmpty(shoppingTypes)) {
            shoppingTypes.forEach(shoppingType -> {
                ShoppingTypeResponseDto shoppingTypeResponseDto = new ShoppingTypeResponseDto();
                shoppingTypeResponseDto.setShoppingTypeDto(shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType));
                if (selectedShoppingTypes.contains(shoppingType)) {
                    shoppingTypeResponseDto.setSelected(true);
                }
                shoppingTypeList.add(shoppingTypeResponseDto);
            });
        }
        return shoppingTypeList;
    }

    /**
     * Get all ShoppingType
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of ShoppingTypeDto
     */
    public Page<ShoppingTypeDto> getAllShoppingType(String searchTerm, Integer page, Integer size, List<UUID> shopLocationUuids) {
        Page<ShoppingType> pageableShoppingType = findShoppingTypeByPageCriteria(searchTerm, page, size, shopLocationUuids);

        // Fetch ShoppingTypes
        LinkedHashSet<ShoppingTypeDto> shoppingTypeDTOs = pageableShoppingType.getContent().stream()
                .map(shoppingType -> shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // Fetch ShopLocationNames
        LinkedHashMap<String, String> shopLocationNamesMap = eventsSupport.getShopLocationNamesMap(shoppingTypeDTOs
                .stream().map(shoppingTypeDto -> eventSupport.getUuidFromString(shoppingTypeDto.getShopLocationUuid())
                ).collect(Collectors.toSet()));

        // Updated ShoppingTypeDto (with ShopLocationName)
        List<ShoppingTypeDto> updatedShoppingTypeDto = shoppingTypeDTOs.stream().map(shoppingTypeDto -> {
            shoppingTypeDto.setShopLocationName(shopLocationNamesMap.get(shoppingTypeDto.getShopLocationUuid()));
            return shoppingTypeDto;
        }).toList();

        return new PageImpl<>(updatedShoppingTypeDto, pageableShoppingType.getPageable(), pageableShoppingType.getTotalElements());
    }

    public Set<ShoppingTypeDto> getShoppingTypesByEvent(UUID eventUuid) {
        Set<UUID> shoppingTypeUuidSet = new HashSet<>();
        Event shoppingEvent = eventRepository.findByUuid(eventUuid);
        shoppingTypeUuidSet.add(shoppingEvent.getReferenceId());
        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findByShoppingEvent(shoppingEvent);
        if(CollectionUtils.isNotEmpty(eventWorkItems)) {
        /*List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository.findAllByReferenceIdIn(
                eventWorkItems.stream().map(EventWorkItem::getUuid).collect(Collectors.toList()));

        Set<ShoppingType> shoppingTypes = shoppingTypeWorkItems.stream().map(ShoppingTypeWorkItem::getShoppingType).collect(Collectors.toSet());*/
            Set<UUID> shoppingTypeUuids = eventWorkItems.stream().map(eventWorkItem -> eventWorkItem.getEvent().getReferenceId()).collect(Collectors.toSet());
            shoppingTypeUuidSet.addAll(shoppingTypeUuids);
        }
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findAllByUuidIn(shoppingTypeUuidSet);
        // Added filter to remove other primary shopping types
        shoppingTypes.removeIf(shoppingType -> shoppingType.getIsPrimary() && Objects.nonNull(
                shoppingEvent.getReferenceId()) && !shoppingEvent.getReferenceId().equals(shoppingType.getUuid())
        );

        return shoppingTypes.stream().map(shoppingType ->
                shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType)).collect(Collectors.toSet());
    }

    /**
     * Find ShoppingType by PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of ShoppingType
     */
    private Page<ShoppingType> findShoppingTypeByPageCriteria(String searchTerm, Integer page, Integer size, List<UUID> shopLocationUuids) {
        Pageable pageable = PageRequest.of(page,size);
        Page<ShoppingType> pageShoppingType = shoppingTypeRepository.findAll(new Specification<ShoppingType>() {
            @Override
            public Predicate toPredicate(Root<ShoppingType> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Filter by Shop Location
                if (CollectionUtils.isNotEmpty(shopLocationUuids)) {
                    predicates.add(criteriaBuilder.and(root.get("shopLocationUuid").in(shopLocationUuids)));
                }

                // Search on shoppingTypeDescription, shoppingTypeCode
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("shoppingTypeDescription")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("shoppingTypeCode")), "%" +
                                    searchTerm.toUpperCase() + "%"))
                    );
                }

                // Search on status Active
                predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get("status"), StatusList.Active.name())));

                // Search on deleted
                predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));

                return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
            }
        }, pageable);
        pageShoppingType.getTotalElements();        // get total elements
        pageShoppingType.getTotalPages();           // get total pages
        pageShoppingType.getContent();       // get List of ShoppingType
        return pageShoppingType;
    }

}