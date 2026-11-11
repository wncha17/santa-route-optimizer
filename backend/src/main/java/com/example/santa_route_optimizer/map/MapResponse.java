package com.example.santa_route_optimizer.map;

import java.util.List;

public record MapResponse(
        long id,
        String name,
        int rows,
        int cols,
        List<String> grid,
        Point start,
        List<House> houses
) {
    public static MapResponse from(GridMap map) {
        return new MapResponse(
                map.getId(), map.getName(), map.getRows(), map.getCols(),
                map.getGrid(), map.getStart(), map.getHouses());
    }
}
