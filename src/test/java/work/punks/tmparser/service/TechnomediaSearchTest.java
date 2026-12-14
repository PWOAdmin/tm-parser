package work.punks.tmparser.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import work.punks.pwproductcommon.Product;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TechnomediaSearchTest {

    private final RestClient.Builder clientBuilder = RestClient.builder()
            .baseUrl("https://www.tehnomedia.rs/search/find.html");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(clientBuilder).build();
    private final TechnomediaSearch search = new TechnomediaSearch(clientBuilder.build(), "rec");

    @Test
    void returnsOnlyCompleteProducts() {
        String html = """
                <div class="tm-product-single">
                  <div class="product-image">
                    <a aria-label="  Television  "></a><img src="/images/tv.jpg">
                  </div>
                  <div class="product-price">12.345,67 RSD</div>
                  <button class="add-cart" ida=" 42 "></button>
                </div>
                <div class="tm-product-single">
                  <div class="product-image"><img src="/images/missing-name.jpg"></div>
                  <div class="product-price">1.000,00 RSD</div>
                  <button class="add-cart" ida="43"></button>
                </div>
                <div class="tm-product-single">
                  <div class="product-image"><a aria-label="Bad price"></a><img src="/bad.jpg"></div>
                  <div class="product-price">Call for price</div>
                  <button class="add-cart" ida="44"></button>
                </div>
                <div class="tm-product-single">
                  <div class="product-image"><a aria-label="Unsafe image"></a><img src="javascript:alert(1)"></div>
                  <div class="product-price">1.000,00 RSD</div>
                  <button class="add-cart" ida="45"></button>
                </div>
                """;
        server.expect(requestTo("https://www.tehnomedia.rs/search/find.html?rec=tv"))
                .andRespond(withSuccess(html, MediaType.TEXT_HTML));

        List<Product> products = search.search(" tv ");

        server.verify();
        assertEquals(1, products.size());
        Product product = products.get(0);
        assertEquals("Television", product.getProductName());
        assertEquals("/images/tv.jpg", product.getPhotoUrl());
        assertEquals("42", product.getInternalId());
        assertEquals(new BigDecimal("12345.67"), product.getPrice());
    }

    @Test
    void emptyQueryAndEmptyResponseReturnNoProducts() {
        assertTrue(search.search(null).isEmpty());
        assertTrue(search.search("  ").isEmpty());
        server.expect(requestTo("https://www.tehnomedia.rs/search/find.html?rec=tv"))
                .andRespond(withSuccess("", MediaType.TEXT_HTML));

        assertTrue(search.search("tv").isEmpty());
        server.verify();
    }
}
