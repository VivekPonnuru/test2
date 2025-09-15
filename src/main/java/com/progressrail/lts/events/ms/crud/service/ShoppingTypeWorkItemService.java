package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.ModificationShoppingTypeDto;
import com.progressrail.lts.events.common.dto.ShopCountResponseDto;
import com.progressrail.lts.events.common.dto.ShoppingTypeWorkItemDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.*;
import com.progressrail.lts.events.ms.crud.jpa.repository.*;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.*;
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
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.MODIFICATION_MANDATORY;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.WORK_ITEM_CODE_MD;
import static java.util.stream.Collectors.groupingBy;

@Service
public class ShoppingTypeWorkItemService {

    @Autowired
    private ShoppingTypeWorkItemRepository shoppingTypeWorkItemRepository;

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private ShoppingTypeRepository shoppingTypeRepository;

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private ShoppingTypeSupport shoppingTypeSupport;

    @Autowired
    private ShoppingTypeWorkItemSupport shoppingTypeWorkItemSupport;

    public List<ShoppingTypeWorkItemDto> getAll() {
        List<ShoppingTypeWorkItemDto> shoppingTypeWorkItemDtos = new ArrayList<>();
        shoppingTypeWorkItemRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> shoppingTypeWorkItemDtos.add(
                shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(x)));

        return shoppingTypeWorkItemDtos;
    }

    public ShoppingTypeWorkItemDto getByUuid(@NonNull final String uuid) {
        return shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItemRepository
                .findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public ShoppingTypeWorkItemDto createShoppingTypeWorkItem(final ShoppingTypeWorkItemDto shoppingTypeWorkItemDto) {
        return shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItemRepository
                .save(shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemDtoToShoppingTypeWorkItem(shoppingTypeWorkItemDto)));
    }

    public ShoppingTypeWorkItemDto updateByUuid(@NonNull final String uuid, ShoppingTypeWorkItemDto shoppingTypeWorkItemDto) {
        ShoppingTypeWorkItem shoppingTypeWorkItem = shoppingTypeWorkItemRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemDtoToShoppingTypeWorkItem(shoppingTypeWorkItem, shoppingTypeWorkItemDto);

        return shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItemRepository.save(shoppingTypeWorkItem));
    }

    public ShoppingTypeWorkItemDto deleteByUuid(@NonNull final String uuid) {
        ShoppingTypeWorkItem shoppingTypeWorkItem  = shoppingTypeWorkItemRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        shoppingTypeWorkItem.setDeleted(true);
        shoppingTypeWorkItem.setStatus(StatusList.InActive.name());
        return shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItemRepository.save(shoppingTypeWorkItem));
    }

    /**
     * Update ShoppingTypeWorkItem by ShoppingType and Modification
     *
     * @param modificationShoppingType ModificationShoppingTypeDto
     * @return List of ShoppingTypeWorkItemDto
     */
    public List<ShoppingTypeWorkItemDto> updateByShoppingType(ModificationShoppingTypeDto modificationShoppingType) {
        if (Objects.nonNull(modificationShoppingType)) {
            List<ShoppingTypeWorkItemDto> shoppingTypeWorkItemDtos = new ArrayList<>();
            List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository
                    .findByShoppingTypeIds(modificationShoppingType.getShoppingTypeUIds());
            if (CollectionUtils.isNotEmpty(shoppingTypeWorkItems)) {
                shoppingTypeWorkItems.forEach(shoppingTypeWorkItem -> {
                    shoppingTypeWorkItem.setReferenceId(eventSupport.getUuidFromString(modificationShoppingType
                            .getModification().getUuid()));
                    shoppingTypeWorkItemDtos.add(shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(
                            shoppingTypeWorkItemRepository.save(shoppingTypeWorkItem)));
                });
                return shoppingTypeWorkItemDtos;
            }
            return shoppingTypeWorkItemDtos;
        }
        throw new ResourceNotFoundException(MODIFICATION_MANDATORY);
    }

    /**
     * Get ShoppingTypeWorkItemByModification
     *
     * @param modificationUuid ModificationUuid
     * @return List of ShoppingTypeWorkItemDto
     */
    public List<ShoppingTypeWorkItemDto> getShoppingTypeWorkItemByModification(String modificationUuid) {
        if (StringUtils.isNotBlank(modificationUuid)) {
            List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository.findAllByReferenceId(
                    eventSupport.getUuidFromString(modificationUuid));
            if (CollectionUtils.isNotEmpty(shoppingTypeWorkItems)) {
                LinkedHashMap<String, String> shopLocationNamesMap = eventsSupport.getShopLocationNamesMap(shoppingTypeWorkItems
                        .stream().map(shoppingTypeWorkItem -> shoppingTypeWorkItem.getShoppingType().getShopLocationUuid()
                        ).collect(Collectors.toSet()));
                return shoppingTypeWorkItems.stream().map(shoppingTypeWorkItem -> {
                    ShoppingTypeWorkItemDto shoppingTypeWorkItemDto = shoppingTypeWorkItemSupport
                            .mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItem);
                    shoppingTypeWorkItemDto.getShoppingType().setShopLocationName(shopLocationNamesMap.get(
                            shoppingTypeWorkItemDto.getShoppingType().getShopLocationUuid()));
                    return shoppingTypeWorkItemDto;
                }).sorted(Comparator.comparing(
                        shoppingTypeWorkItemDto -> shoppingTypeWorkItemDto.getShoppingType().getShopLocationName()))
                        .collect(Collectors.toList());
            }
            return Collections.emptyList();
        }
        throw new ResourceNotFoundException(MODIFICATION_MANDATORY);
    }

    public List<ShopCountResponseDto> getShopCountWithShopLocation(UUID shopLocationUuid) {
        List<ShoppingType> shoppingTypes = shoppingTypeRepository.findByShopLocationUuidAndIsPrimaryTrue(shopLocationUuid);
        List<ShopCountResponseDto> shopCountResponse = new ArrayList<>();
        if (CollectionUtils.isNotEmpty(shoppingTypes)) {
            Map<UUID, ShoppingType> shoppingTypeMap = shoppingTypes.stream().collect(Collectors.toMap(ShoppingType::getUuid, Function.identity()));
            List<Event> eventList = eventRepository.findByReferenceIdInAndStatusIn(
                    shoppingTypeMap.keySet().stream().toList(), Arrays.asList(StatusList.SHOPPED.name()));
            if(CollectionUtils.isNotEmpty(eventList)) {
                Map<UUID, List<Event>> shoppingTypeEventsMap = eventList.stream().collect(groupingBy(Event::getReferenceId));
                /*List<EventWorkItem> eventWorkItemList = eventWorkItemRepository.findAllByEventWorkItemIdIn(
                        eventList.stream().map(Event::getEventWorkItemId).collect(Collectors.toSet()));
                eventWorkItemRepository.findAllByEventWorkItemIdIn(
                        eventList.stream().map(Event::getEventWorkItemId).collect(Collectors.toSet())).stream().collect(
                        Collectors.toMap(EventWorkItem::getEventWorkItemId, Function.identity()));*/
                shoppingTypes.stream().forEach(shoppingType -> {
                    // here instead of shopping type workitems get list of workitems
                /*List<ShoppingTypeWorkItem> shoppingTypeWorkItems = shoppingTypeWorkItemRepository
                        .findByShoppingTypeAndReferenceIdIsNotNull(shoppingType);
                List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByUuidIn(shoppingTypeWorkItems
                        .stream().map(ShoppingTypeWorkItem::getReferenceId).collect(Collectors.toSet()));*/
                    List<Event> events = shoppingTypeEventsMap.get(shoppingType.getUuid());
                    if(CollectionUtils.isNotEmpty(events)) {
                        List<EventWorkItem> eventWorkItems = eventWorkItemRepository.findAllByEventWorkItemIdIn(
                                events.stream().map(Event::getEventWorkItemId).collect(Collectors.toSet()));
                        if (CollectionUtils.isNotEmpty(eventWorkItems)) {
                            ShopCountResponseDto shopCountResponseDto = new ShopCountResponseDto();
                            shopCountResponseDto.setShoppingType(shoppingTypeSupport.mapShoppingTypeToShoppingTypeDto(shoppingType));
                            shopCountResponseDto.setEvents(eventWorkItems.stream().map(
                                            eventWorkItem -> eventSupport.mapEventToEventDto(eventWorkItem.getEvent()))
                                    .filter(eventDto -> StringUtils.equals(eventDto.getStatus(), StatusList.SHOPPED.name()))
                                    .collect(Collectors.toList()));

                            shopCountResponse.add(shopCountResponseDto);
                        }
                    }
                });
            }
        }
        return shopCountResponse;
    }

    public Map<UUID, List<ShopCountResponseDto>> getShopCountWithShopLocations(List<UUID> shopLocationUuids) {
        Map<UUID, List<ShopCountResponseDto>> shopLocationsCount = new HashMap<>();
        shopLocationUuids.forEach(shopLocation -> {
            List<ShopCountResponseDto> shopCountWithShopLocation = getShopCountWithShopLocation(shopLocation);
            shopLocationsCount.put(shopLocation, shopCountWithShopLocation);
        });

        return shopLocationsCount;
    }

    /**
     * Create ShoppingTypeWorkItem by ShoppingType
     *
     * @param modificationShoppingType ModificationShoppingTypeDto
     * @return List of ShoppingTypeWorkItemDto
     */
    public List<ShoppingTypeWorkItemDto> createByShoppingType(ModificationShoppingTypeDto modificationShoppingType) {
        if (Objects.nonNull(modificationShoppingType)) {
            List<ShoppingTypeWorkItemDto> shoppingTypeWorkItemList = new ArrayList<>();

            // WorkItem Type (Modification)
            WorkItemType workItemType = workItemTypeRepository.findByWorkItemCode(WORK_ITEM_CODE_MD);

            modificationShoppingType.getShoppingTypeUIds().forEach(shoppingTypeUId -> {
                // Shopping Type
                ShoppingType shoppingType = shoppingTypeRepository.findByShoppingTypeId(shoppingTypeUId);

                // Create ShoppingTypeWorkItem
                ShoppingTypeWorkItem shoppingTypeWorkItem = createShoppingTypeWorkItem(shoppingType, workItemType, modificationShoppingType.getModification().getModificationTitle(),
                        modificationShoppingType.getModification().getUuid(), modificationShoppingType.getModification().getCreatedBy(),
                        modificationShoppingType.getModification().getLastUpdatedBy());

                shoppingTypeWorkItemList.add(shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItem));

            });

            return shoppingTypeWorkItemList;
        }
        throw new ResourceNotFoundException(MODIFICATION_MANDATORY);
    }

    /**
     * Create ShoppingTypeWorkItem
     *
     * @param shoppingType shoppingType
     * @param workItemType workItemType
     * @param workItemDescription workItemDescription
     * @param referenceId referenceId
     * @param createdBy createdBy
     * @param lastUpdatedBy lastUpdatedBy
     * @return ShoppingTypeWorkItem
     */
    private ShoppingTypeWorkItem createShoppingTypeWorkItem(ShoppingType shoppingType, WorkItemType workItemType, String workItemDescription, String referenceId,
                                                             String createdBy, String lastUpdatedBy) {
        ShoppingTypeWorkItem shoppingTypeWorkItem = new ShoppingTypeWorkItem();
        shoppingTypeWorkItem.setShoppingType(shoppingType);
        shoppingTypeWorkItem.setWorkItemType(workItemType);
        shoppingTypeWorkItem.setWorkItemDescription(workItemDescription);
        shoppingTypeWorkItem.setDisplayOrder(0);
        shoppingTypeWorkItem.setReferenceId(eventSupport.getUuidFromString(referenceId));
        shoppingTypeWorkItem.setStatus(StatusList.Active.name());
        shoppingTypeWorkItem.setDeleted(false);
        shoppingTypeWorkItem.setCreatedBy(createdBy);
        shoppingTypeWorkItem.setLastUpdatedBy(lastUpdatedBy);
        return shoppingTypeWorkItemRepository.save(shoppingTypeWorkItem);
    }
    /** Get All ShoppingTypeWorkItem
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return ShoppingTypeWorkItemDto
     */
    public Page<ShoppingTypeWorkItemDto> getAllShoppingTypeWorkItem(String searchTerm, Integer page, Integer size, List<UUID> workItemTypeUuids) {
        Page<ShoppingTypeWorkItem> pageableShoppingTypeWorkItem = findShoppingTypeWorkItemByPageCriteria(searchTerm, page, size, workItemTypeUuids);
        LinkedHashSet<ShoppingTypeWorkItemDto> shoppingTypeWorkItemDTOs = pageableShoppingTypeWorkItem.getContent().stream()
                .map(shoppingTypeWorkItem -> shoppingTypeWorkItemSupport.mapShoppingTypeWorkItemToShoppingTypeWorkItemDto(shoppingTypeWorkItem))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PageImpl<>(shoppingTypeWorkItemDTOs.stream().toList(), pageableShoppingTypeWorkItem.getPageable(), pageableShoppingTypeWorkItem.getTotalElements());
    }

    /** Find ShoppingTypeWorkItem By PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return ShoppingTypeWorkItem
     */

    private Page<ShoppingTypeWorkItem> findShoppingTypeWorkItemByPageCriteria(String searchTerm, Integer page, Integer size, List<UUID> workItemTypeUuids) {
        Pageable pageable = PageRequest.of(page,size);
        Page<ShoppingTypeWorkItem> pageShoppingTypeWorkItem = shoppingTypeWorkItemRepository.findAll(new Specification<ShoppingTypeWorkItem>() {
            @Override
            public Predicate toPredicate(Root<ShoppingTypeWorkItem> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Filter by workItemTypes
                if (CollectionUtils.isNotEmpty(workItemTypeUuids)) {
                    predicates.add(criteriaBuilder.and(root.join("workItemType").get("uuid").in(workItemTypeUuids)));
                }

                // Search on workItemDescription
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("workItemDescription")), "%" +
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
        pageShoppingTypeWorkItem.getTotalElements();        // get total elements
        pageShoppingTypeWorkItem.getTotalPages();           // get total pages
        pageShoppingTypeWorkItem.getContent();       // get List of ShoppingTypeWorkItem
        return pageShoppingTypeWorkItem;
    }

}