package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.ModificationDto;
import com.progressrail.lts.events.common.dto.ModificationEventDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.Modification;
import com.progressrail.lts.events.ms.crud.jpa.entity.ModificationType;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.ModificationRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.*;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Service
public class ModificationService {

    @Autowired
    private ModificationRepository modificationRepository;

    @Autowired
    private EventsSupport eventsSupport;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private ModificationSupport modificationSupport;

    /**
     * Get all Modification's
     *
     * @return List of ModificationDto
     */
    public List<ModificationDto> getAll() {
        List<ModificationDto> modificationDtoList = new ArrayList<>();
        modificationRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false)
                .forEach(modification -> modificationDtoList.add(modificationSupport.mapModificationToModificationDto(modification)));
        return modificationDtoList;
    }

    /**
     * Get Modification by UUID
     *
     * @param uuid UUID
     * @return ModificationDto
     */
    public ModificationDto getByUuid (String uuid) {
        Modification modification = modificationRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(modification)) {
            return modificationSupport.mapModificationToModificationDto(modification);
        }
        throw new ResourceNotFoundException(String.format(MODIFICATION_IS_NOT_AVAILABLE, uuid));
    }

    /**
     * Create Modification
     *
     * @param modificationDto ModificationDto
     * @return ModificationDto
     */
    public ModificationDto createModification (final ModificationDto modificationDto) {
        ModificationType modificationType = eventsSupport.validateAndGetModificationType(modificationDto);
        if (StringUtils.equals(modificationType.getStatus(), StatusList.Active.name())) {
            Modification modification = modificationRepository.save(modificationSupport.mapModificationDtoToModification(
                    modificationDto, modificationType, new Modification()));
            ModificationDto savedModificationDto = modificationSupport.mapModificationToModificationDto(modification);
            savedModificationDto.setUuid(eventSupport.getStringFromUuid(modification.getUuid()));
            return savedModificationDto;
        }
        throw new ResourceNotFoundException(MODIFICATION_TYPE_STATUS_SHOULD_BE_ACTIVE);
    }

    /**
     * Update Modification by UUID
     *
     * @param uuid UUID
     * @param modificationDto ModificationDto
     * @return Updated ModificationDto
     */
    public ModificationDto updateByUuid(@NonNull final String uuid, final ModificationDto modificationDto) {
        if (!StringUtils.equals(uuid, modificationDto.getUuid())) {
            throw new ResourceNotFoundException(String.format(MODIFICATION_UUID_SHOULD_SAME, uuid, modificationDto.getUuid()));
        }
        ModificationType modificationType = eventsSupport.validateAndGetModificationType(modificationDto);
        Modification modification = modificationRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(modification)) {
            Modification updatedModification = modificationRepository.save(modificationSupport.mapModificationDtoToModification
                    (modificationDto, modificationType, modification));
            return modificationSupport.mapModificationToModificationDto(updatedModification);
        }
        throw new ResourceNotFoundException(String.format(MODIFICATION_IS_NOT_AVAILABLE, uuid));
    }

    /**
     * Delete Modification by UUID
     *
     * @param uuid UUID
     * @return ModificationDto
     */
    public ModificationDto deleteByUuid(@NonNull final String uuid) {
        Modification modification = modificationRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(modification)) {
            modification.setStatus(StatusList.InActive.name());
            modification.setDeleted(true);
            return modificationSupport.mapModificationToModificationDto(modificationRepository.save(modification));
        }
        throw new ResourceNotFoundException(String.format(MODIFICATION_IS_NOT_AVAILABLE, uuid));
    }

    /**
     * Get Modification by search term
     *
     * @param searchTerm Search term
     * @return List of modificationDto
     */
    public List<ModificationDto> getModificationByModNumberOrModDescription(final String searchTerm) {
        List<Modification> modifications = modificationRepository.findBySearchTerm(searchTerm);
        if (CollectionUtils.isNotEmpty(modifications)) {
            return modifications.stream().map(modification -> modificationSupport.mapModificationToModificationDto(modification
            )).collect(Collectors.toList());
        }
        throw new ResourceNotFoundException(String.format(MODIFICATIONS_NOT_FOUND_FOR_GIVEN_SEARCH_TERM, searchTerm));
    }

    /**
     * Get ModificationDto by Modification Title or Number, Status, ModificationTypes
     *
     * @param searchTerm SearchTerm used to search Modification Title or Number
     * @param status Status
     * @param modificationTypes List of ModificationTypes
     * @param page Page Number
     * @param size Size
     * @return ModificationDto
     */
    public Page<ModificationEventDto> getAllModifications(String searchTerm, String status, List<Long> modificationTypes, Integer page, Integer size,
                                                          String sortingOrder) {
        Page<Modification> pageableModification = findModificationsByPageCriteria(searchTerm, status, modificationTypes, page, size, sortingOrder);
        LinkedHashSet<ModificationEventDto> modificationEventDTOs = pageableModification.getContent().stream()
                .map(modification -> modificationSupport.mapModificationToModificationEventDto(modification))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<ModificationEventDto> modificationEventDtoList = getEventDetailsForModification(modificationEventDTOs);
        return new PageImpl<>(modificationEventDtoList, pageableModification.getPageable(), pageableModification.getTotalElements());
    }

    /**
     * Find Modifications by search
     *
     * @param searchTerm SearchTerm used to search Modification Title or Number
     * @param status Status
     * @param modificationTypes List of ModificationTypes
     * @param page Page Number
     * @param size Size
     * @return Page of Modifications
     */
    private Page<Modification> findModificationsByPageCriteria(String searchTerm, String status, List<Long> modificationTypes,
                                                                  Integer page, Integer size, String sortingOrder) {
        Pageable pageable = null;
        if (StringUtils.isBlank(sortingOrder) || StringUtils.equalsIgnoreCase(sortingOrder, SortingOrder.DESC.name())) {
            pageable = PageRequest.of(page, size, Sort.by(MOD_CREATED_DATE).descending());
        } else {
            pageable = PageRequest.of(page, size, Sort.by(MOD_CREATED_DATE).ascending());
        }
        Page<Modification> pageModification = modificationRepository.findAll(new Specification<Modification>() {
            @Override
            public Predicate toPredicate(Root<Modification> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Search on modificationTitle, modificationNumber
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("modificationTitle")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("modificationNumber")), "%" +
                                    searchTerm.toUpperCase() + "%"))
                    );
                }

                // Search on modificationType
                if (CollectionUtils.isNotEmpty(modificationTypes)) {
                    predicates.add(criteriaBuilder.and(root.join("modificationType").get("modificationTypeId").in(modificationTypes)));
                }

                // Search on status OPEN/CLOSED
                if (StringUtils.isNotBlank(status)) {
                    if (StringUtils.equals(status, StatusList.OPEN.name())) {
                        predicates.add(criteriaBuilder.and(criteriaBuilder.isNull(root.get("modificationClosedDate"))));
                    } else if (StringUtils.equals(status, StatusList.CLOSED.name())) {
                        predicates.add(criteriaBuilder.and(criteriaBuilder.isNotNull(root.get("modificationClosedDate"))));
                    }
                }

                // Search on status Active
                predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get("status"), StatusList.Active.name())));

                // Search on deleted
                predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));

                return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
            }
        }, pageable);
        pageModification.getTotalElements();        // get total elements
        pageModification.getTotalPages();           // get total pages
        pageModification.getContent();       // get List of Modification
        return pageModification;
    }

    /**
     * Get event details for Modification
     *
     * @param modificationEventList ModificationEventDto List
     * @return List of ModificationEventDto
     */
    private List<ModificationEventDto> getEventDetailsForModification(LinkedHashSet<ModificationEventDto> modificationEventList) {

        List<ModificationEventDto> modificationEvents = new ArrayList<>();

        LinkedHashMap<UUID, ModificationEventDto> hashMap = new LinkedHashMap<>();

        modificationEventList.forEach(modificationEventDto -> {
            hashMap.put(eventSupport.getUuidFromString(modificationEventDto.getUuid()), modificationEventDto);
        });

        List<Event> events = eventRepository.findByReferenceIdInAndStatusIn(hashMap.keySet().stream().toList(),
                List.of(StatusList.OPEN.name(), StatusList.CLOSED.name()));

        Map<UUID, List<Event>> collect = events.stream().collect(Collectors.groupingBy(Event::getReferenceId));

        hashMap.keySet().forEach(uuid -> {
            ModificationEventDto modificationEventDto = hashMap.get(uuid);
            List<Event> eventList = collect.get(uuid);
            if (CollectionUtils.isNotEmpty(eventList)) {
                modificationEventDto.setTotalEventsCount(eventList.size());
                long closedEventsCount = eventList.stream().filter(event -> StringUtils.equals(event.getStatus(),
                        StatusList.CLOSED.name())).count();
                modificationEventDto.setClosedEventsCount((int) closedEventsCount);
                double completedPercentage = closedEventsCount * HUNDRED / (double) eventList.size();
                BigDecimal bd = new BigDecimal(completedPercentage).setScale(SCALE_2, RoundingMode.HALF_UP);
                modificationEventDto.setCompletedEventsPercentage(bd.doubleValue());
            } else {
                modificationEventDto.setTotalEventsCount(ZERO);
                modificationEventDto.setClosedEventsCount(ZERO);
                modificationEventDto.setCompletedEventsPercentage(DEFAULT_PERCENTAGE);
            }
            modificationEvents.add(modificationEventDto);
        });

        return modificationEvents;
    }

}
