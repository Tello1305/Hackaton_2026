package com.uai.hackaton_base.modules.items.web;

import com.uai.hackaton_base.shared.api.ApiResponse;
import com.uai.hackaton_base.modules.items.application.dto.ItemRequest;
import com.uai.hackaton_base.modules.items.application.dto.ItemResponse;
import com.uai.hackaton_base.modules.items.application.ItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * CRUD REST de Item (plantilla para copiar):
 *   GET    /api/items                 ?name=texto&status=ACTIVE  (filtros opcionales)
 *   GET    /api/items/page            ?page=0&size=10&sort=name,asc
 *   GET    /api/items/{id}
 *   POST   /api/items
 *   PUT    /api/items/{id}
 *   DELETE /api/items/{id}          solo ADMIN y SUPERVISOR (ejemplo de permiso por rol)
 */
@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ItemResponse>>> findAll(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(itemService.search(name, status)));
    }

    @GetMapping("/page")
    public ResponseEntity<ApiResponse<Page<ItemResponse>>> findPage(
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(itemService.findAll(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ItemResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(itemService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ItemResponse>> create(@Valid @RequestBody ItemRequest request) {
        ItemResponse created = itemService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.ok("Item creado correctamente", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ItemResponse>> update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Item actualizado correctamente", itemService.update(id, request)));
    }

    // Ejemplo de acción restringida por rol: quita esta línea si cualquiera puede eliminar.
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        itemService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Item eliminado correctamente", null));
    }
}
