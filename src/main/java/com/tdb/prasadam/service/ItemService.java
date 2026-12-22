package com.tdb.prasadam.service;

import com.tdb.prasadam.dto.ItemRequest;
import com.tdb.prasadam.dto.ItemResponse;
import com.tdb.prasadam.entity.Item;
import com.tdb.prasadam.exception.ApiException;
import com.tdb.prasadam.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ItemService {

    private final ItemRepository items;
    private final TempleService temples;

    public ItemService(ItemRepository items, TempleService temples) {
        this.items = items;
        this.temples = temples;
    }

    @Transactional
    public ItemResponse create(Long templeId, ItemRequest request) {
        temples.requireTemple(templeId);
        String name = request.name().trim();
        requireNameIsFree(templeId, name, null);
        boolean active = request.active() == null || request.active();
        return ItemResponse.from(items.save(new Item(templeId, name, request.price(), active,
                request.dailyLimit())));
    }

    @Transactional
    public ItemResponse update(Long templeId, Long itemId, ItemRequest request) {
        Item item = find(templeId, itemId);
        String name = request.name().trim();
        requireNameIsFree(templeId, name, itemId);
        boolean active = request.active() == null ? item.isActive() : request.active();
        Integer dailyLimit = request.dailyLimit() == null ? item.getDailyLimit() : request.dailyLimit();
        item.update(name, request.price(), active, dailyLimit);
        return ItemResponse.from(item);
    }

    @Transactional
    public void removeDailyLimit(Long templeId, Long itemId) {
        find(templeId, itemId).removeDailyLimit();
    }

    @Transactional(readOnly = true)
    public ItemResponse get(Long templeId, Long itemId) {
        return ItemResponse.from(find(templeId, itemId));
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> list(Long templeId) {
        temples.requireTemple(templeId);
        return items.findByTempleIdOrderById(templeId).stream().map(ItemResponse::from).toList();
    }

    private Item find(Long templeId, Long itemId) {
        temples.requireTemple(templeId);
        return items.findByIdAndTempleId(itemId, templeId)
                .orElseThrow(() -> ApiException.notFound("Item " + itemId + " not found in temple " + templeId));
    }

    private void requireNameIsFree(Long templeId, String name, Long ownId) {
        items.findByTempleIdAndNameIgnoreCase(templeId, name)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw ApiException.conflict("Temple " + templeId + " already has an item named " + name);
                });
    }
}
