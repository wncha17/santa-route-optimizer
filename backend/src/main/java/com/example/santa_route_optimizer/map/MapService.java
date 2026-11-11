package com.example.santa_route_optimizer.map;

import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MapService {

    private final MapRepository mapRepository;

    public List<GridMap> findAll() {
        return mapRepository.findAll();
    }

    public GridMap getById(long id) {
        return mapRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.MAP_NOT_FOUND, "id가 " + id + "인 지도가 없어요"));
    }

    /** 검증에 실패하면 GridMap 생성자에서 예외가 나서 id 를 쓰지 않는다. */
    public GridMap create(String name, List<String> grid) {
        return mapRepository.save(new GridMap(name, grid));
    }
}
