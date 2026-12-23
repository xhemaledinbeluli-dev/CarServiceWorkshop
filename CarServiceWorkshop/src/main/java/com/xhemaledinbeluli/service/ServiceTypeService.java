package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.ServiceType;
import com.xhemaledinbeluli.repository.ServiceTypeRepository;

import java.sql.SQLException;
import java.util.List;

/** The catalogue of services (FR-11). Only for the manager. A service is never deleted, because old orders use it. */
public class ServiceTypeService {

    private final ServiceTypeRepository repository;

    public ServiceTypeService(ServiceTypeRepository repository) {
        this.repository = repository;
    }

    public List<ServiceType> findAll(boolean includeInactive) throws SQLException {
        return repository.findAll(includeInactive);
    }

    /** Saves a new service (id 0) or the changes to an existing one. */
    public void save(ServiceType type) throws SQLException {
        CurrentUser.checkIsManager();
        String name = Validation.required(type.name(), "Name", 100);
        if (type.standardPrice() == null) {
            throw new IllegalArgumentException("Enter the price.");
        }
        if (type.standardHours() == null || type.standardHours().signum() == 0) {
            throw new IllegalArgumentException("Hours must be greater than 0.");
        }
        if (repository.nameExists(name, type.serviceTypeId())) {
            throw new IllegalArgumentException("A service with this name already exists.");
        }

        ServiceType clean = new ServiceType(type.serviceTypeId(), name,
                type.standardPrice(), type.standardHours(), type.active());
        if (type.serviceTypeId() == 0) {
            repository.create(clean);
        } else {
            repository.update(clean);
        }
    }
}
