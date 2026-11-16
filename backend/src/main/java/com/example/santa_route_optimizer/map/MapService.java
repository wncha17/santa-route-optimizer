package com.example.santa_route_optimizer.map;

import com.example.santa_route_optimizer.algorithm.ReachabilityDfs;
import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import java.util.List;
import java.util.StringJoiner;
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

    /**
     * 지도를 검사하고 저장한다.
     * 형식이 틀리면 GridMap 생성자에서, 갈 수 없는 집이 있으면 DFS 검사에서 예외가 나서 id 를 쓰지 않는다.
     * 그래서 저장된 지도는 항상 모든 집에 갈 수 있다.
     */
    public GridMap create(String name, List<String> grid) {
        GridMap map = new GridMap(name, grid);
        List<Integer> unreachable = ReachabilityDfs.unreachableHouses(map.toCharGrid());
        if (!unreachable.isEmpty()) {
            throw new ApiException(ErrorCode.UNREACHABLE_HOUSE,
                    "출발점에서 갈 수 없는 집이 있어요: " + joinNumbers(unreachable) + "번");
        }
        return mapRepository.save(map);
    }

    /**
     * 저장하지 않고 격자만 검사한다 (지도 만들기 화면이 칸을 바꿀 때마다 부른다).
     * 형식 문제가 있으면 problem 에 첫 번째 문제를 담고, 없으면 DFS 로 갈 수 없는 집을 찾는다.
     */
    public MapCheckResponse check(List<String> grid) {
        int houseCount = countChar(grid, 'H');
        int snowCount = countChar(grid, '*');
        GridMap map;
        try {
            map = GridMap.forCheck(grid);
        } catch (ApiException e) {
            return new MapCheckResponse(false, houseCount, snowCount, e.getMessage(), List.of());
        }
        List<Integer> unreachable = ReachabilityDfs.unreachableHouses(map.toCharGrid());
        return new MapCheckResponse(unreachable.isEmpty(), houseCount, snowCount, null, unreachable);
    }

    private static int countChar(List<String> grid, char target) {
        if (grid == null) {
            return 0;
        }
        int count = 0;
        for (String row : grid) {
            if (row == null) {
                continue;
            }
            for (int i = 0; i < row.length(); i++) {
                if (row.charAt(i) == target) {
                    count++;
                }
            }
        }
        return count;
    }

    private static String joinNumbers(List<Integer> numbers) {
        StringJoiner joiner = new StringJoiner(", ");
        for (int n : numbers) {
            joiner.add(String.valueOf(n));
        }
        return joiner.toString();
    }
}
