package com.digitalfix.workorders.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
        name = "catalogo-service",
        url = "${CATALOG_URL:http://localhost:8082/api/catalog}",
        configuration = CatalogoFeignConfig.class
)
public interface CatalogoClient {
    @PutMapping("/parts/{id}/deduct")
    Object descontarStock(@PathVariable("id") Integer id,
                          @RequestParam("quantity") Integer quantity,
                          @RequestParam(value = "orderId", required = false) Long orderId);

    @PutMapping("/parts/{id}/restore")
    Object restaurarStock(@PathVariable("id") Integer id,
                          @RequestParam("quantity") Integer quantity,
                          @RequestParam(value = "orderId", required = false) Long orderId);
}
