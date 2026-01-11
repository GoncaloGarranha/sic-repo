/*
MIT License

Copyright (c) 2025, Nuno Datia, ISEL

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/
package sic.saga.demo.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.*;
import sic.saga.demo.order.dto.*;
import sic.saga.demo.order.entity.Sale;
import sic.saga.demo.order.model.ItemList;
import sic.saga.demo.order.model.OrderMessage;
import sic.saga.demo.order.model.SagaLog;
import sic.saga.demo.order.service.OrderService;
import sic.saga.demo.order.service.SalesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * This a simplified (not cmplete) version of what an order service can be.
 * You must implement the SAGA pattern, in its orchestrated variation.
 * */
@RestController
@RestControllerAdvice
public class OrderServiceController {
    private final Logger __logger = LoggerFactory.getLogger(getClass());

    @Autowired
    private OrderService _service;

    @Autowired
    private SalesService salesService;

    @PostMapping("/sales-service/sales")
    public ResponseEntity<SaleResponseDTO> createSale(@RequestBody CreateSaleRequestDTO request) {
        __logger.info("Creating sale for customer: {} in store: {}", request.getCustomerName(), request.getStoreId());

        OrderMessage orderMsg = convertToOrderMessage(request);
        OrderService.State sagaResult = _service.doSaga(orderMsg);

        if (sagaResult == OrderService.State.COMPLETE) {
            return buildSuccessResponse(request.getCustomerEmail());
        }

        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    /**
     * Convert CreateSaleRequestDTO to OrderMessage
     */
    private OrderMessage convertToOrderMessage(CreateSaleRequestDTO request) {
        OrderMessage orderMsg = new OrderMessage();
        orderMsg.setCardid(request.getCardNumber());
        orderMsg.setIssuer(request.getIssuer());
        orderMsg.setStoreId(resolveStoreId(request.getStoreId()));
        orderMsg.setCustomerName(request.getCustomerName());
        orderMsg.setCustomerEmail(request.getCustomerEmail());
        orderMsg.setItemLists(convertItems(request.getItems()));
        return orderMsg;
    }

    private String resolveStoreId(String requestedStoreId) {
        // Default online store when the client omits the store id
        if (requestedStoreId == null || requestedStoreId.trim().isEmpty()) {
            return "S000";
        }
        return requestedStoreId.trim();
    }

    /**
     * Convert SaleItemRequestDTO list to ItemList
     */
    private List<ItemList> convertItems(List<SaleItemRequestDTO> items) {
        List<ItemList> itemLists = new ArrayList<>();
        for (SaleItemRequestDTO item : items) {
            itemLists.add(convertItem(item));
        }
        return itemLists;
    }

    /**
     * Convert single SaleItemRequestDTO to ItemList
     */
    private ItemList convertItem(SaleItemRequestDTO item) {
        ItemList itemList = new ItemList();
        itemList.setSku(item.getSku());
        itemList.setQuantity(item.getQuantity());
        itemList.setUnitPrice(item.getUnitPrice().floatValue());
        return itemList;
    }

    /**
     * Build success response with sale data
     */
    private ResponseEntity<SaleResponseDTO> buildSuccessResponse(String customerEmail) {
        Optional<Sale> saleOpt = salesService.getSalesByCustomer(customerEmail)
                .stream()
                .findFirst();

        if (saleOpt.isPresent()) {
            SaleResponseDTO response = salesService.toResponseDTO(saleOpt.get());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }

        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @GetMapping("/sales-service/sales/{saleId}")
    public ResponseEntity<SaleResponseDTO> getSale(@PathVariable Long saleId) {
        Optional<Sale> saleOpt = salesService.getSaleById(saleId);

        if (saleOpt.isPresent()) {
            SaleResponseDTO response = salesService.toResponseDTO(saleOpt.get());
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.notFound().build();
    }

    @Operation(summary = "Get stock of a product across all stores with global price")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock and price retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    @GetMapping("/sales-service/inventory/product/{sku}")
    public ResponseEntity<ProductInventoryResponseDTO> getProductStock(@PathVariable String sku) {
        __logger.info("Getting stock and price for product SKU: {}", sku);
        ProductInventoryResponseDTO response = _service.getProductInventory(sku);

        if (response == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(response);
    }


    @GetMapping("/order-service/{sagaId}")
    public ResponseEntity<String> createRequest(@PathVariable Long sagaId) throws Exception {
        // process the object
        SagaLog s = _service.getSaga(sagaId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(new ObjectMapper().writeValueAsString(s), headers, HttpStatus.OK);
    }

}

