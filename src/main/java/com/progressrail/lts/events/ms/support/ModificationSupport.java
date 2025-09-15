package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.ModificationDto;
import com.progressrail.lts.events.common.dto.ModificationEventDto;
import com.progressrail.lts.events.common.dto.ModificationTypeDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.Modification;
import com.progressrail.lts.events.ms.crud.jpa.entity.ModificationType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class ModificationSupport {

    @Autowired
    private EventsUtils eventsUtils;

    /**
     * Converting the ModificationTypes to ModificationTypeDto
     *
     * @param modificationType ModificationType
     * @return ModificationTypeDto ModificationTypeDto
     */
    public ModificationTypeDto mapModificationTypeToModificationTypeDto(ModificationType modificationType) {
        ModificationTypeDto modificationTypesDto = ModificationTypeDto.builder().build();
        modificationTypesDto.setModificationTypeId(modificationType.getModificationTypeId());
        if (Objects.nonNull(modificationType.getUuid())) {
            modificationTypesDto.setUuid(eventsUtils.getStringFromUuid(modificationType.getUuid()));
        }
        modificationTypesDto.setCreatedBy(modificationType.getCreatedBy());
        modificationTypesDto.setCreatedDate(modificationType.getCreatedDate());
        modificationTypesDto.setStatus(modificationType.getStatus());
        modificationTypesDto.setIsDeleted(modificationType.getDeleted());
        modificationTypesDto.setLastUpdatedBy(modificationType.getLastUpdatedBy());
        modificationTypesDto.setLastUpdatedDate(modificationType.getLastUpdatedDate());
        modificationTypesDto.setDescription(modificationType.getDescription());
        modificationTypesDto.setNumberTemplate(modificationType.getNumberTemplate());
        return modificationTypesDto;
    }

    /**
     * Map ModificationDto to ModificationType
     *
     * @param modificationDto ModificationDto
     * @param modificationType ModificationType
     * @return Modification
     */
    public Modification mapModificationDtoToModification(ModificationDto modificationDto, ModificationType modificationType,
                                                         Modification modification) {
        modification.setUuid(eventsUtils.getUuidFromString(modificationDto.getUuid()));
        modification.setModificationNumber(modificationDto.getModificationNumber());
        modification.setModificationTitle(modificationDto.getModificationTitle());
        modification.setModificationType(modificationType);
        modification.setModificationGroup(modificationDto.getModificationGroup());
        modification.setModificationSequenceNumber(modificationDto.getModificationSequenceNumber());
        modification.setReferenceId(eventsUtils.getUuidFromString(modificationDto.getReferenceId()));
        modification.setModificationCreatedDate(modificationDto.getModificationCreatedDate());
        modification.setModificationClosedDate(modificationDto.getModificationClosedDate());
        modification.setModificationParentId(eventsUtils.getUuidFromString(modificationDto.getModificationParentUid()));
        modification.setModificationMetricId(eventsUtils.getUuidFromString(modificationDto.getModificationMetricId()));
        modification.setModificationMetricDate(modificationDto.getModificationMetricDate());
        modification.setModificationMetricValue(modificationDto.getModificationMetricValue());
        modification.setStatus(modificationDto.getStatus());
        modification.setDeleted(modificationDto.getIsDeleted());
        modification.setCreatedBy(modificationDto.getCreatedBy());
        modification.setLastUpdatedBy(modificationDto.getLastUpdatedBy());
        modification.setCreatedDate(modificationDto.getCreatedDate());
        modification.setLastUpdatedDate(modificationDto.getLastUpdatedDate());
        return modification;
    }

    /**
     * Map ModificationToModificationDto
     *
     * @param modification Modification
     * @return ModificationDto
     */
    public ModificationDto mapModificationToModificationDto(Modification modification) {
        ModificationDto modificationDto = new ModificationDto();
        modificationDto.setModificationId(modification.getModificationId());
        modificationDto.setUuid(eventsUtils.getStringFromUuid(modification.getUuid()));
        modificationDto.setModificationNumber(modification.getModificationNumber());
        modificationDto.setModificationTitle(modification.getModificationTitle());
        if (Objects.nonNull(modification.getModificationType())) {
            modificationDto.setModificationType (mapModificationTypeToModificationTypeDto(modification.getModificationType()));
        }
        modificationDto.setModificationGroup(modification.getModificationGroup());
        modificationDto.setModificationSequenceNumber(modification.getModificationSequenceNumber());
        modificationDto.setReferenceId(eventsUtils.getStringFromUuid(modification.getReferenceId()));
        modificationDto.setModificationCreatedDate(modification.getModificationCreatedDate());
        modificationDto.setModificationClosedDate(modification.getModificationClosedDate());
        modificationDto.setModificationParentUid(eventsUtils.getStringFromUuid(modification.getModificationParentId()));
        modificationDto.setModificationMetricId(eventsUtils.getStringFromUuid(modification.getModificationMetricId()));
        modificationDto.setModificationMetricDate(modification.getModificationMetricDate());
        modificationDto.setModificationMetricValue(modification.getModificationMetricValue());
        modificationDto.setStatus(modification.getStatus());
        modificationDto.setIsDeleted(modification.getDeleted());
        modificationDto.setCreatedBy(modification.getCreatedBy());
        modificationDto.setLastUpdatedBy(modification.getLastUpdatedBy());
        modificationDto.setCreatedDate(modification.getCreatedDate());
        modificationDto.setLastUpdatedDate(modification.getLastUpdatedDate());
        return modificationDto;
    }

    /**
     * Map Modification to ModificationEventDto
     *
     * @param modification Modification
     * @return ModificationEventDto
     */
    public ModificationEventDto mapModificationToModificationEventDto(Modification modification) {
        ModificationEventDto modificationEventDto = new ModificationEventDto();
        modificationEventDto.setModificationId(modification.getModificationId());
        modificationEventDto.setUuid(eventsUtils.getStringFromUuid(modification.getUuid()));
        modificationEventDto.setModificationNumber(modification.getModificationNumber());
        modificationEventDto.setModificationTitle(modification.getModificationTitle());
        if (Objects.nonNull(modification.getModificationType())) {
            modificationEventDto.setModificationType (mapModificationTypeToModificationTypeDto(modification.getModificationType()));
        }
        modificationEventDto.setModificationGroup(modification.getModificationGroup());
        modificationEventDto.setModificationSequenceNumber(modification.getModificationSequenceNumber());
        modificationEventDto.setReferenceId(eventsUtils.getStringFromUuid(modification.getReferenceId()));
        modificationEventDto.setModificationCreatedDate(modification.getModificationCreatedDate());
        modificationEventDto.setModificationClosedDate(modification.getModificationClosedDate());
        modificationEventDto.setModificationParentUid(eventsUtils.getStringFromUuid(modification.getModificationParentId()));
        modificationEventDto.setModificationMetricId(eventsUtils.getStringFromUuid(modification.getModificationMetricId()));
        modificationEventDto.setModificationMetricDate(modification.getModificationMetricDate());
        modificationEventDto.setModificationMetricValue(modification.getModificationMetricValue());
        modificationEventDto.setStatus(modification.getStatus());
        modificationEventDto.setIsDeleted(modification.getDeleted());
        modificationEventDto.setCreatedBy(modification.getCreatedBy());
        modificationEventDto.setLastUpdatedBy(modification.getLastUpdatedBy());
        modificationEventDto.setCreatedDate(modification.getCreatedDate());
        modificationEventDto.setLastUpdatedDate(modification.getLastUpdatedDate());
        return modificationEventDto;
    }

    /**
     * Converting the ModificationTypeDto to ModificationTypes
     *
     * @param modificationTypeDto ModificationTypeDto
     * @return ModificationType ModificationType
     */
    public ModificationType mapModificationTypeDtoToModificationType(ModificationTypeDto modificationTypeDto) {
        ModificationType modificationType = new ModificationType();
        modificationType.setDescription(modificationTypeDto.getDescription());
        modificationType.setNumberTemplate(modificationTypeDto.getNumberTemplate());
        modificationType.setCreatedBy(modificationTypeDto.getCreatedBy());
        modificationType.setCreatedDate(modificationTypeDto.getCreatedDate());
        modificationType.setStatus(StatusList.Active.name());
        modificationType.setDeleted(modificationTypeDto.getIsDeleted());
        modificationType.setLastUpdatedBy(modificationTypeDto.getLastUpdatedBy());
        return modificationType;
    }

    /**
     * Map ModificationTypeDto to ModificationType
     *
     * @param modificationType ModificationType
     * @param modificationTypeDto ModificationTypeDto
     * @return ModificationType
     */
    public ModificationType mapModificationTypeDtoToModificationType(ModificationType modificationType, ModificationTypeDto modificationTypeDto) {
        modificationType.setDescription(modificationTypeDto.getDescription());
        modificationType.setNumberTemplate(modificationTypeDto.getNumberTemplate());
        modificationType.setCreatedBy(modificationTypeDto.getCreatedBy());
        modificationType.setCreatedDate(modificationTypeDto.getCreatedDate());
        modificationType.setStatus(modificationTypeDto.getStatus());
        modificationType.setDeleted(modificationTypeDto.getIsDeleted());
        modificationType.setLastUpdatedBy(modificationTypeDto.getLastUpdatedBy());
        return modificationType;
    }
}
