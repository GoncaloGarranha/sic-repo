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
package sic.saga.demo.stock.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sic.saga.demo.stock.dto.StoreSubscriptionDTO;
import sic.saga.demo.stock.entity.Inventory;
import sic.saga.demo.stock.entity.InventoryId;
import sic.saga.demo.stock.exception.*;
import sic.saga.demo.stock.repository.InventoryRepository;
import sic.saga.demo.stock.repository.ProductRepository;
import sic.saga.demo.stock.repository.StoreRepository;

import sic.saga.demo.stock.entity.Store;
import sic.saga.demo.stock.entity.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import lombok.extern.slf4j.Slf4j;

/**
 * This a simplified version of what an stock service can be.
 */
@Slf4j
@Service
public class StockService {

    // Regex patterns for validation
    private static final Pattern STORE_CODE_PATTERN = Pattern.compile("^ST-\\d{3}$");
    private static final Pattern SKU_PATTERN = Pattern.compile("^P\\d{4}$");

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Validates store code format (ST-XXX)
     */
    private void validateStoreCodeFormat(String storeCode) {
        if (storeCode == null || !STORE_CODE_PATTERN.matcher(storeCode).matches()) {
            throw new InvalidStoreCodeFormatException(storeCode);
        }
    }

    /**
     * Validates SKU format (PXXXX)
     */
    private void validateSkuFormat(String sku) {
        if (sku == null || !SKU_PATTERN.matcher(sku).matches()) {
            throw new InvalidSkuFormatException(sku);
        }
    }

    /**
     * Returns the stock of a given product across all stores.
     */

    @Transactional(readOnly = true)
    public List<Inventory> inventoryBySKU(String sku) {
        validateSkuFormat(sku);

        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException(sku));

        return inventoryRepository.findByIdProductId(product.getId());
    }

    /**
     * Returns the stock of a given product in a specific store.
     */
    @Transactional(readOnly = true)
    public Inventory inventoryByStoreAndSKU(String storeCode, String sku) {
        validateStoreCodeFormat(storeCode);
        validateSkuFormat(sku);

        Store store = storeRepository.findByCode(storeCode)
                .orElseThrow(() -> new StoreNotFoundException(storeCode));

        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException(sku));

        return inventoryRepository
                .findByIdStoreIdAndIdProductId(store.getId(), product.getId())
                .orElseThrow(() -> new InventoryNotFoundException(storeCode, sku));
    }

    /**
     * Updates stock information coming from a store.
     */
    @Transactional
    public Inventory updateStock(String storeCode, String sku, int quantity) {
        validateStoreCodeFormat(storeCode);
        validateSkuFormat(sku);

        if (quantity < 0) {
            throw new InvalidQuantityException(quantity);
        }

        Optional<Store> store = storeRepository.findByCode(storeCode);

        if (!store.isPresent()) {
            throw new StoreNotFoundException(storeCode);
        }

        Optional<Product> product = productRepository.findBySku(sku);
        if (!product.isPresent()) {
            throw new ProductNotFoundException(sku);
        }

        Inventory inventory = inventoryRepository
                .findByIdStoreIdAndIdProductId(store.get().getId(), product.get().getId())
                .orElse(new Inventory(new InventoryId(store.get().getId(), product.get().getId()), BigDecimal.ZERO));

        inventory.setQtyOnHand(BigDecimal.valueOf(quantity));
        return inventoryRepository.save(inventory);
    }

    /**
     * Decreases stock to support **online** sales.
     */

    @Transactional
    public Inventory decreaseStock(String storeCode, String sku, int quantity) {
        validateStoreCodeFormat(storeCode);
        validateSkuFormat(sku);

        if (quantity <= 0) {
            throw new InvalidQuantityException(quantity);
        }

        Inventory inventory = inventoryByStoreAndSKU(storeCode, sku);


        if (inventory.getQtyOnHand().compareTo(BigDecimal.valueOf(quantity)) < 0) {
            throw new InsufficientStockException(
                    storeCode,
                    sku,
                    inventory.getQtyOnHand()
            );
        }

        inventory.setQtyOnHand(
                inventory.getQtyOnHand().subtract(BigDecimal.valueOf(quantity))
        );
        return inventoryRepository.save(inventory);
    }

    public void createDynamicSubscription(
            String storeCode,
            String host,
            int port,
            String dbName,
            String username,
            String password
    ) {
        // 1. Format validation using existing logic
        validateStoreCodeFormat(storeCode);

        // 2. Generate a unique subscription name for PostgreSQL
        String subName = "sub_inventory_" + storeCode.toLowerCase().replace("-", "_");

        // 3. Build the native SQL command
        // Ensure the publication 'pub_inventory_store' is already created in the store DB
        String sql = String.format(
                "CREATE SUBSCRIPTION %s " +
                        "CONNECTION 'host=%s port=%d dbname=%s user=%s password=%s' " +
                        "PUBLICATION pub_inventory_store " +
                        "WITH (copy_data = true, create_slot = true, enabled = true)",
                subName, host, port, dbName, username, password
        );

        try {
            log.info("Creating logical subscription for {}: {}", storeCode, subName);
            jdbcTemplate.execute(sql);
        } catch (Exception e) {
            log.error("Error creating subscription for store {}", storeCode, e);
            throw new RuntimeException("Technical failure connecting to the store database: " + e.getMessage());
        }
    }
}
