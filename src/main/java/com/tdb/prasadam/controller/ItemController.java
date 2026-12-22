package com.tdb.prasadam.controller;

import com.tdb.prasadam.dto.ItemRequest;
import com.tdb.prasadam.dto.ItemResponse;
import com.tdb.prasadam.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/temples/{templeId}/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping
    public ResponseEntity<ItemResponse> create(@PathVariable Long templeId, @Valid @RequestBody ItemRequest request) {
        ItemResponse item = itemService.create(templeId, request);
        return ResponseEntity.created(URI.create("/api/temples/" + templeId + "/items/" + item.id())).body(item);
    }

    @GetMapping
    public List<ItemResponse> list(@PathVariable Long templeId) {
        return itemService.list(templeId);
    }

    @GetMapping("/{itemId}")
    public ItemResponse get(@PathVariable Long templeId, @PathVariable Long itemId) {
        return itemService.get(templeId, itemId);
    }

    @PutMapping("/{itemId}")
    public ItemResponse update(@PathVariable Long templeId, @PathVariable Long itemId,
                               @Valid @RequestBody ItemRequest request) {
        return itemService.update(templeId, itemId, request);
    }

    @DeleteMapping("/{itemId}/daily-limit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDailyLimit(@PathVariable Long templeId, @PathVariable Long itemId) {
        itemService.removeDailyLimit(templeId, itemId);
    }
}
