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

package sic.saga.demo.store.controller;

import sic.saga.demo.store.dto.*;
import sic.saga.demo.store.service.HeadQuarterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/hq")
public class HeadQuarterController {


    private final HeadQuarterService hqService;

    @Autowired
    public HeadQuarterController(HeadQuarterService hqService) {
        this.hqService = hqService;
    }

    /**
     * Fetches the complete catalog of products.
     * @return A list of ProductDTO representing all products.
     */

    @Operation(summary = "Get all products.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Products retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ProductDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/products")
    public List<ProductDTO> getAllProducts() {
        return hqService.getAllProducts()
                .stream()
                .map(ProductMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Fetches a product by its SKU.
     * @param sku The SKU of the product to retrieve.
     * @return A ResponseEntity containing the ProductDTO if found, or a 404 Not Found status.
     * */
    @Operation(summary = "Get a product by SKU.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product retrieved successfully",
                    content = @Content(schema = @Schema(implementation = ProductDTO.class))),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "400", description = "SKU malformed")
    })
    @GetMapping("/products/{sku}")
    public ResponseEntity<ProductDTO> getProduct(@PathVariable String sku) {
        return hqService.getProduct(sku) != null ?
                ResponseEntity.ok(ProductMapper.toDTO(hqService.getProduct(sku))) :
                ResponseEntity.notFound().build();
    }


    /**
     * Fetches all stores.
     * @return A list of StoreDTO representing all stores.
     */
    @Operation(summary = "Get all stores.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stores retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = StoreDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/stores")
    public List<StoreDTO> getAllStores() {
        return hqService.getAllStores()
                .stream()
                .map(StoreMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Fetches a store by its code.
     * @param code The code of the store to retrieve.
     * @return A ResponseEntity containing the StoreDTO if found, or a 404 Not Found status.
     */
    @Operation(summary = "Get a store by code.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Store retrieved successfully",
                    content = @Content(schema = @Schema(implementation = StoreDTO.class))),
            @ApiResponse(responseCode = "404", description = "Store not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "400", description = "Store code malformed")
    })
    @GetMapping("/stores/{code}")
    public ResponseEntity<StoreDTO> getStore(@PathVariable String code) {
        return hqService.getStore(code) != null ?
                ResponseEntity.ok(StoreMapper.toDTO(hqService.getStore(code))) :
                ResponseEntity.notFound().build();
    }


    /**
     * Fetches all customers.
     * @return A list of CustomerProfileDTO representing all customers.
     */
    @Operation(summary = "Get all customers.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Customers retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = CustomerProfileDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/customers")
    public List<CustomerProfileDTO> getAllCustomers() {
        return hqService.getAllCustomers()
                .stream()
                .map(CustomerProfileMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Fetches sales by store ID.
     * @param storeId The ID of the store.
     * @return A list of SaleDTO representing the sales of the specified store.
     */
    @Operation(summary = "Get sales by store.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sales retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = SaleDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/stores/{storeId}/sales")
    public List<SaleDTO> getSalesByStore(@PathVariable Long storeId) {
        return hqService.getSalesByStore(storeId)
                .stream()
                .map(SaleMapper::toDTO)
                .collect(Collectors.toList());
    }

    /** Fetches sale items by sale ID.
     * @param saleId The ID of the sale.
     * @return A list of SaleItemDTO representing the items of the specified sale.
     */
    @Operation(summary = "Get sale items by sale ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sale items retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = SaleItemDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/sales/{saleId}/items")
    public List<SaleItemDTO> getSaleItemsBySale(@PathVariable Long saleId) {
        return hqService.getSaleItemsBySale(saleId)
                .stream()
                .map(SaleItemMapper::toDTO)
                .collect(Collectors.toList());
    }

    /** Fetches payments by sale ID.
     * @param saleId The ID of the sale.
     * @return A list of PaymentDTO representing the payments of the specified sale.
     */
    @Operation(summary = "Get payments by sale ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Payments retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = PaymentDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/sales/{saleId}/payments")
    public List<PaymentDTO> getPaymentsBySale(@PathVariable Long saleId) {
        return hqService.getPaymentsBySale(saleId)
                .stream()
                .map(PaymentMapper::toDTO)
                .collect(Collectors.toList());
    }

    // ----------------- Stock -----------------
    /*@Operation(summary = "Get stock quantity of a product in a store.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock retrieved successfully",
                    content = @Content(schema = @Schema(implementation = StockDTO.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/stock/{storeId}/{productId}")
    public InventoryDTO getStock(@PathVariable Long storeId,
                             @PathVariable Long productId) {
        return InventoryMapper.toDTO(hqService.getStock(storeId, productId));
    }*/
}
