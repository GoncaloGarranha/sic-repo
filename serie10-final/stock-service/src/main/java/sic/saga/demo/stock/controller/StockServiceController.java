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
package sic.saga.demo.stock.controller;

import sic.saga.demo.stock.dto.*;
import sic.saga.demo.stock.entity.Inventory;
import sic.saga.demo.stock.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * This a simplified (not complete) version of what an stock service can be.
 * */
@RestController
@RequestMapping("/stock-service")
public class StockServiceController {
   
    @Autowired
    private StockService stockService;


    @Operation(summary = "Get stock of a product across all stores")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock retrieved successfully",
                    content = @Content(schema = @Schema(implementation = Inventory.class))),
            @ApiResponse(responseCode = "400", description = "Invalid product SKU")
    })
    @GetMapping("/inventory/product/{sku}")
    public List<InventoryDTO> getInventoryByProduct(@PathVariable String sku) {
        return stockService.inventoryBySKU(sku)
                .stream()
                .map(InventoryMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Operation(summary = "Get stock of a product in a specific store")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock retrieved successfully",
                    content = @Content(schema = @Schema(implementation = Inventory.class))),
            @ApiResponse(responseCode = "400", description = "Invalid store or product")
    })
    @GetMapping("/inventory/store/{storeCode}/product/{sku}")
    public InventoryDTO getInventoryByStoreAndProduct(
            @PathVariable String storeCode,
            @PathVariable String sku) {

        return InventoryMapper.toDTO(
                stockService.inventoryByStoreAndSKU(storeCode, sku)
        );
    }

    @Operation(summary = "Update stock information coming from a store")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock updated successfully",
                    content = @Content(schema = @Schema(implementation = Inventory.class))),
            @ApiResponse(responseCode = "400", description = "Invalid store or product")
    })
    @PostMapping("/inventory/update")
    public InventoryDTO updateStock(
            @RequestBody UpdateStockRequestDTO request) {

        Inventory inventory = stockService.updateStock(
                request.getStoreCode(),
                request.getSku(),
                request.getQuantity()
        );

        return InventoryMapper.toDTO(inventory);

    }

    @Operation(summary = "Decrease stock to support online sales")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock decreased successfully",
                    content = @Content(schema = @Schema(implementation = Inventory.class))),
            @ApiResponse(responseCode = "400", description = "Insufficient stock")
    })
    @PostMapping("/inventory/decrease")
    public InventoryDTO decreaseStock(
            @RequestBody DecreaseStockRequestDTO request) {

        Inventory inventory = stockService.decreaseStock(
                request.getStoreCode(),
                request.getSku(),
                request.getQuantity()
        );

        return InventoryMapper.toDTO(inventory);
    }

    @Operation(summary = "Subscribe to a new store's database for logical replication")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Subscription created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid store code or connection details")
    })
    @PostMapping("/inventory/subscribe-store")
    public void subscribeStore(@RequestBody StoreSubscriptionDTO request) {
        stockService.createDynamicSubscription(
                request.getStoreCode(),
                request.getHost(),
                request.getPort(),
                request.getDbName(),
                request.getUsername(),
                request.getPassword()
        );
    }

}

