package com.tdb.prasadam.service;

import com.tdb.prasadam.exception.ApiException;
import com.tdb.prasadam.repository.TempleRepository;
import org.springframework.stereotype.Service;

@Service
public class TempleService {

    private final TempleRepository temples;

    public TempleService(TempleRepository temples) {
        this.temples = temples;
    }

    public void requireTemple(Long templeId) {
        if (!temples.existsById(templeId)) {
            throw ApiException.notFound("Temple " + templeId + " not found");
        }
    }
}
