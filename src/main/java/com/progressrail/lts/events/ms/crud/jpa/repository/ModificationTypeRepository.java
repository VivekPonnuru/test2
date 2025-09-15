package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.ModificationType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface ModificationTypeRepository extends CrudRepository<ModificationType, Long>, JpaSpecificationExecutor<ModificationType> {
    ModificationType findByUuid(UUID uuid);

    List<ModificationType> findAllByStatusAndDeleted(String status, Boolean deleted);
}
