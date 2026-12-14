package com.uai.hackaton_base.modules.items.application;

import com.uai.hackaton_base.modules.items.application.dto.ItemRequest;
import com.uai.hackaton_base.modules.items.application.dto.ItemResponse;
import com.uai.hackaton_base.modules.items.domain.Item;
import com.uai.hackaton_base.modules.items.infrastructure.ItemRepository;
import com.uai.hackaton_base.shared.application.BaseCrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * CRUD de Item usando la plantilla BaseCrudService.
 * Para una entidad nueva: copia esta clase y solo implementa toEntity / applyUpdate / toResponse.
 */
@Service
public class ItemService extends BaseCrudService<Item, Long, ItemRequest, ItemResponse> {

    private static final String DEFAULT_STATUS = "ACTIVE";

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        super(itemRepository, "Item");
        this.itemRepository = itemRepository;
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> search(String name, String status) {
        boolean hasName = StringUtils.hasText(name);
        boolean hasStatus = StringUtils.hasText(status);

        List<Item> items;
        if (hasName && hasStatus) {
            items = itemRepository.findByNameContainingIgnoreCaseAndStatusIgnoreCase(name.trim(), status.trim());
        } else if (hasName) {
            items = itemRepository.findByNameContainingIgnoreCase(name.trim());
        } else if (hasStatus) {
            items = itemRepository.findByStatusIgnoreCase(status.trim());
        } else {
            items = itemRepository.findAll();
        }
        return items.stream().map(this::toResponse).toList();
    }

    @Override
    protected Item toEntity(ItemRequest request) {
        return Item.builder()
                .name(request.name().trim())
                .description(request.description())
                .status(normalizeStatus(request.status()))
                .build();
    }

    @Override
    protected void applyUpdate(Item item, ItemRequest request) {
        item.setName(request.name().trim());
        item.setDescription(request.description());
        item.setStatus(normalizeStatus(request.status()));
    }

    @Override
    protected ItemResponse toResponse(Item item) {
        return ItemResponse.from(item);
    }

    private String normalizeStatus(String status) {
        return StringUtils.hasText(status) ? status.trim().toUpperCase() : DEFAULT_STATUS;
    }
}
