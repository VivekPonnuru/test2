package com.progressrail.lts.events.ms.crud.service;


import com.progressrail.lts.events.common.dto.ModificationEventDto;
import com.progressrail.lts.events.common.dto.ModificationTypeDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.Modification;
import com.progressrail.lts.events.ms.crud.jpa.entity.ModificationType;
import com.progressrail.lts.events.ms.crud.jpa.repository.ModificationTypeRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.EventSupport;
import com.progressrail.lts.events.ms.support.ModificationSupport;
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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.MODIFICATION_TYPE_NOT_AVAILABLE;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.MODIFICATION_TYPE_UUID_SHOULD_SAME;


@Service
public class ModificationTypeService {
    @Autowired
    private ModificationTypeRepository modificationTypeRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private ModificationSupport modificationSupport;

    public List<ModificationTypeDto> getAll() {
        List<ModificationTypeDto> modificationTypesDtos = new ArrayList<>();
        modificationTypeRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> modificationTypesDtos.add(modificationSupport.mapModificationTypeToModificationTypeDto(x)));

        return modificationTypesDtos;
    }

    public ModificationTypeDto getByUuid(@NonNull final String uuid) {
        ModificationType modificationType = modificationTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(modificationType)) {
            return modificationSupport.mapModificationTypeToModificationTypeDto(modificationType);
        }
        throw new ResourceNotFoundException(String.format(MODIFICATION_TYPE_NOT_AVAILABLE, uuid));
    }

    /**
     * Creating the modification types
     *
     * @param modificationTypeDto ModificationTypeDto
     * @return ModificationTypeDto
     */
    public ModificationTypeDto createModificationTypes(final ModificationTypeDto modificationTypeDto) {

        ModificationType modificationType = modificationTypeRepository.save(modificationSupport.mapModificationTypeDtoToModificationType(modificationTypeDto));
        ModificationTypeDto createdModificationType = modificationSupport.mapModificationTypeToModificationTypeDto(modificationType);
        createdModificationType.setUuid(eventSupport.getStringFromUuid(modificationType.getUuid()));

        return createdModificationType;
    }

    /**
     * Update ModificationType
     *
     * @param uuid UUID
     * @param modificationTypeDto ModificationTypeDto
     * @return Updated ModificationTypeDto
     */
    public ModificationTypeDto updateByUuid(@NonNull final String uuid, final ModificationTypeDto modificationTypeDto) {
        if (!StringUtils.equals(uuid, modificationTypeDto.getUuid())) {
            throw new ResourceNotFoundException(String.format(MODIFICATION_TYPE_UUID_SHOULD_SAME, uuid, modificationTypeDto.getUuid()));
        }
        ModificationType modificationType = modificationTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(modificationType)) {
            ModificationType updatedModificationType = modificationTypeRepository
                    .save(modificationSupport.mapModificationTypeDtoToModificationType(modificationType, modificationTypeDto));
            return modificationSupport.mapModificationTypeToModificationTypeDto(updatedModificationType);
        }
        throw new ResourceNotFoundException(String.format(MODIFICATION_TYPE_NOT_AVAILABLE, uuid));
    }

    /**
     * Delete ModificationType by UUID
     *
     * @param uuid UUID
     * @return Deleted ModificationTypeDto
     */
    public ModificationTypeDto deleteByUuid(@NonNull final String uuid) {
        ModificationType modificationType = modificationTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        if (Objects.nonNull(modificationType)) {
            modificationType.setStatus(StatusList.InActive.name());
            modificationType.setDeleted(true);
            return modificationSupport.mapModificationTypeToModificationTypeDto(modificationTypeRepository.save(modificationType));
        }
        throw new ResourceNotFoundException(String.format(MODIFICATION_TYPE_NOT_AVAILABLE, uuid));
    }

    /**
     * Get all ModificationTypes
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of ModificationTypeDto
     */
    public Page<ModificationTypeDto> getAllModificationTypes(String searchTerm, Integer page, Integer size) {
        Page<ModificationType> pageableModificationType = findModificationTypesByPageCriteria(searchTerm, page, size);
        LinkedHashSet<ModificationTypeDto> modificationTypeDTOs = pageableModificationType.getContent().stream()
                .map(modification -> modificationSupport.mapModificationTypeToModificationTypeDto(modification))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PageImpl<>(modificationTypeDTOs.stream().toList(), pageableModificationType.getPageable(), pageableModificationType.getTotalElements());
    }

    /**
     * Find ModificationTypes By PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of ModificationType
     */
    private Page<ModificationType> findModificationTypesByPageCriteria(String searchTerm, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page,size);
        Page<ModificationType> pageModificationType = modificationTypeRepository.findAll(new Specification<ModificationType>() {
            @Override
            public Predicate toPredicate(Root<ModificationType> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Search on description, numberTemplate
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("description")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("numberTemplate")), "%" +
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
        pageModificationType.getTotalElements();        // get total elements
        pageModificationType.getTotalPages();           // get total pages
        pageModificationType.getContent();       // get List of ModificationType
        return pageModificationType;
    }
}
