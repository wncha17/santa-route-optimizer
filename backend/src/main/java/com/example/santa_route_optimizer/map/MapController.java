package com.example.santa_route_optimizer.map;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/maps")
@RequiredArgsConstructor
public class MapController {

    private final MapService mapService;

    @GetMapping
    public List<MapResponse> findAll() {
        return mapService.findAll().stream()
                .map(MapResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MapResponse create(@RequestBody CreateMapRequest request) {
        return MapResponse.from(mapService.create(request.name(), request.grid()));
    }

    /** 저장하지 않고 검사만 한다. 문제가 있어도 에러가 아니라 200 + 결과로 돌려준다. */
    @PostMapping("/check")
    public MapCheckResponse check(@RequestBody CheckMapRequest request) {
        return mapService.check(request.grid());
    }
}
