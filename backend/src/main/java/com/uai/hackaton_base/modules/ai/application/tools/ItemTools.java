package com.uai.hackaton_base.modules.ai.application.tools;

import com.uai.hackaton_base.modules.items.application.ItemService;
import com.uai.hackaton_base.modules.items.application.dto.ItemRequest;
import com.uai.hackaton_base.modules.items.application.dto.ItemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Herramientas que el asistente puede usar sobre los Items.
 * EJEMPLO para copiar: cada método @Tool es una acción que la IA decide cuándo ejecutar.
 * La "description" es lo que la IA lee para saber para qué sirve: escríbela clara y concreta.
 * Reglas: delega siempre en el Service (ahí viven las validaciones) y devuelve DTOs, nunca entidades.
 */
@Component
@RequiredArgsConstructor
public class ItemTools {

    private final ItemService itemService;

    @Tool(description = "Busca items del sistema. Sin filtros devuelve todos. Úsala para consultar, listar o contar items.")
    public List<ItemResponse> buscarItems(
            @ToolParam(required = false, description = "Texto que debe contener el nombre") String nombre,
            @ToolParam(required = false, description = "Estado exacto, por ejemplo ACTIVE o INACTIVE") String estado
    ) {
        return itemService.search(nombre, estado);
    }

    @Tool(description = "Cuenta cuántos items hay en cada estado. Úsala para resúmenes y totales.")
    public Map<String, Long> contarItemsPorEstado() {
        return itemService.findAll().stream()
                .collect(Collectors.groupingBy(ItemResponse::status, TreeMap::new, Collectors.counting()));
    }

    @Tool(description = "Crea un item nuevo y devuelve el item creado con su id.")
    public ItemResponse crearItem(
            @ToolParam(description = "Nombre del item, máximo 150 caracteres") String nombre,
            @ToolParam(required = false, description = "Descripción, máximo 500 caracteres") String descripcion,
            @ToolParam(required = false, description = "Estado inicial. Si se omite queda ACTIVE") String estado
    ) {
        return itemService.create(new ItemRequest(nombre, descripcion, estado));
    }

    @Tool(description = "Cambia el estado de un item existente, identificado por su id.")
    public ItemResponse cambiarEstadoItem(
            @ToolParam(description = "Id numérico del item") Long id,
            @ToolParam(description = "Nuevo estado, por ejemplo ACTIVE o INACTIVE") String estado
    ) {
        ItemResponse actual = itemService.findById(id);
        return itemService.update(id, new ItemRequest(actual.name(), actual.description(), estado));
    }
}
