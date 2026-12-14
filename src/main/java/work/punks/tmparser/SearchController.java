package work.punks.tmparser;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import work.punks.pwproductcommon.ProductSearchResponse;
import work.punks.tmparser.service.TechnomediaSearch;

import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
public class SearchController {

    private final TechnomediaSearch technomediaSearch;
    @GetMapping("search")
    public ProductSearchResponse search(@RequestParam String query){
        ProductSearchResponse response = new ProductSearchResponse();
        response.setTimestamp(LocalDateTime.now());
        response.setProducts(technomediaSearch.search(query));
        return response;
    }
}
