package work.punks.tmparser.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import work.punks.pwproductcommon.Product;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TechnomediaSearch {

    private static final Pattern PRICE_PATTERN = Pattern.compile(
            "(?<![\\d.,])(?:\\d{1,3}(?:[.\\s]\\d{3})+|\\d+)(?:,\\d{1,2})?(?![\\d.,])");
    private static final Pattern PAGE_PATTERN = Pattern.compile("[?&]strana=(\\d+)(?:&|$)");

    private final RestClient technomediaRestClient;
    private final String queryParameterName;

    public TechnomediaSearch(RestClient technomediaRestClient,
                             @Value("${technomedia.search-parameter}") String queryParameterName) {
        this.technomediaRestClient = Objects.requireNonNull(technomediaRestClient);
        if (queryParameterName == null || queryParameterName.isBlank()) {
            throw new IllegalArgumentException("Search parameter name must not be blank");
        }
        this.queryParameterName = queryParameterName;
    }

    public List<Product> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        List<Product> products = new ArrayList<>();
        String searchTerm = query.trim();
        int lastPage = 1;
        for (int page = 1; page <= lastPage; page++) {
            int currentPage = page;
            String html = technomediaRestClient.get()
                    .uri(builder -> {
                        builder.queryParam(queryParameterName, searchTerm).queryParam("prikaza", 96);
                        if (currentPage > 1) {
                            builder.queryParam("strana", currentPage);
                        }
                        return builder.build();
                    })
                    .retrieve()
                    .body(String.class);
            if (html == null || html.isBlank()) {
                continue;
            }

            Document document = Jsoup.parse(html);
            lastPage = Math.max(lastPage, findLastPage(document));
            for (Element card : document.getElementsByClass("tm-product-single")) {
                Product product = parseProduct(card);
                if (product != null) {
                    products.add(product);
                }
            }
        }
        return products;
    }

    private int findLastPage(Document document) {
        int lastPage = 1;
        for (Element link : document.select(".pagination-container a.page-link[href]")) {
            Matcher matcher = PAGE_PATTERN.matcher(link.attr("href"));
            if (matcher.find()) {
                try {
                    lastPage = Math.max(lastPage, Integer.parseInt(matcher.group(1)));
                } catch (NumberFormatException ignored) {
                    // Ignore malformed page numbers in the site's navigation.
                }
            }
        }
        return lastPage;
    }

    private Product parseProduct(Element card) {
        Element link = card.selectFirst(".product-image a[aria-label]");
        Element image = card.selectFirst(".product-image img[src]");
        Element priceElement = card.selectFirst(".product-price");
        Element cartButton = card.selectFirst(".add-cart[ida]");
        if (link == null || image == null || priceElement == null || cartButton == null) {
            return null;
        }

        String name = link.attr("aria-label").trim();
        String photoUrl = image.attr("src").trim();
        String internalId = cartButton.attr("ida").trim();
        BigDecimal price = parsePrice(priceElement.text());
        if (name.isEmpty() || !isSafePhotoUrl(photoUrl) || internalId.isEmpty() || price == null) {
            return null;
        }

        Product product = new Product();
        product.setProductName(name);
        product.setPhotoUrl(photoUrl);
        product.setInternalId(internalId);
        product.setPrice(price);
        return product;
    }

    private BigDecimal parsePrice(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = PRICE_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        String amount = matcher.group().replace(".", "").replaceAll("\\s", "").replace(',', '.');
        return new BigDecimal(amount);
    }

    private boolean isSafePhotoUrl(String value) {
        if (value.isEmpty() || value.indexOf('\\') >= 0) {
            return false;
        }
        try {
            URI uri = URI.create(value);
            if (uri.getScheme() == null) {
                return uri.getRawAuthority() == null;
            }
            return ("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
