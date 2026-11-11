package com.example.santa_route_optimizer.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/** 메모리 저장소. 서버를 재시작하면 비워진다. */
@Repository
public class MapRepository {

    // TreeMap 처럼 key(id) 순으로 정렬되면서, 여러 요청이 동시에 와도 안전한 Map
    private final ConcurrentSkipListMap<Long, GridMap> store = new ConcurrentSkipListMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public GridMap save(GridMap map) {
        map.assignId(sequence.incrementAndGet());
        store.put(map.getId(), map);
        return map;
    }

    public List<GridMap> findAll() {
        return new ArrayList<>(store.values());
    }

    public Optional<GridMap> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }
}
