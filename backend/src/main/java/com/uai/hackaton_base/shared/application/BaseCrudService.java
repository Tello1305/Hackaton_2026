package com.uai.hackaton_base.shared.application;

import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reusable CRUD template for hackathon entities.
 * Subclasses only implement entity-DTO mapping and update logic.
 */
public abstract class BaseCrudService<E, ID, Req, Res> {

    private final JpaRepository<E, ID> repository;
    private final String resourceName;

    protected BaseCrudService(JpaRepository<E, ID> repository, String resourceName) {
        this.repository = repository;
        this.resourceName = resourceName;
    }

    @Transactional(readOnly = true)
    public List<Res> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<Res> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Res findById(ID id) {
        return toResponse(getEntityOrThrow(id));
    }

    @Transactional
    public Res create(Req request) {
        E entity = toEntity(request);
        return toResponse(repository.save(entity));
    }

    @Transactional
    public Res update(ID id, Req request) {
        E entity = getEntityOrThrow(id);
        applyUpdate(entity, request);
        // saveAndFlush: ejecuta el UPDATE ya, así updatedAt sale actualizado en la respuesta
        return toResponse(repository.saveAndFlush(entity));
    }

    @Transactional
    public void delete(ID id) {
        E entity = getEntityOrThrow(id);
        repository.delete(entity);
    }

    protected E getEntityOrThrow(ID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(resourceName, id));
    }

    protected abstract E toEntity(Req request);

    protected abstract void applyUpdate(E entity, Req request);

    protected abstract Res toResponse(E entity);
}
