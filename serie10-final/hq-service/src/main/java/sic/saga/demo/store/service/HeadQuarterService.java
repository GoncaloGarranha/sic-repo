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
package sic.saga.demo.store.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sic.saga.demo.store.entity.*;
import sic.saga.demo.store.exception.HeadQuarterException;
import sic.saga.demo.store.exception.InputFormatException;
import sic.saga.demo.store.exception.ResourceNotFoundException;
import sic.saga.demo.store.repository.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class HeadQuarterService {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    //#region Repositories
    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final StorePriceOverrideRepository priceOverrideRepository;
    private final LocalProductStorageRepository storageRepository;
    private final CustomerProfileRepository customerRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final PaymentRepository paymentRepository;

    @Autowired
    public HeadQuarterService(
            ProductRepository productRepository,
            StoreRepository storeRepository,
            StorePriceOverrideRepository priceOverrideRepository,
            LocalProductStorageRepository storageRepository,
            CustomerProfileRepository customerRepository,
            SaleRepository saleRepository,
            SaleItemRepository saleItemRepository,
            PaymentRepository paymentRepository) {
        this.productRepository = productRepository;
        this.storeRepository = storeRepository;
        this.priceOverrideRepository = priceOverrideRepository;
        this.storageRepository = storageRepository;
        this.customerRepository = customerRepository;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.paymentRepository = paymentRepository;
    }

    /**
     * Retrieves a product by its unique SKU.
     * @param sku The stock keeping unit identifier.
     * @return The found Product entity.
     * @throws InputFormatException if the SKU format is invalid.
     * @throws ResourceNotFoundException if no product exists with the given SKU.
     */
    public Product getProduct(String sku) {
        if (sku == null || !sku.matches("^P\\d{4}$")) {
            throw new InputFormatException("Invalid SKU format. Expected PXXXX (e.g., P0001).");
        }
        Product product = productRepository.findBySku(sku);
        if (product == null) {
            throw new ResourceNotFoundException("Product with SKU " + sku + " not found.");
        }
        return product;
    }

    /**
    * Retrieves a store by its unique code.
    * @param code The store code identifier.
    * @return The found Store entity.
    * @throws InputFormatException if the store code format is invalid.
    * @throws ResourceNotFoundException if no store exists with the given code.
    * */
    public Store getStore(String code) {
        if (code == null || !code.matches("^ST-\\d{3}$")) {
            throw new InputFormatException("Invalid store code format. Expected ST-XXX (e.g., ST-001).");
        }
        Store store = storeRepository.findByCode(code);
        if (store == null) {
            throw new ResourceNotFoundException("Store with code " + code + " not found.");
        }
        return store;
    }

    /**
     * Retrieves all products in the system.
     * @return A list of all Product entities.
     * */
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    /**
     * Retrieves all stores in the system.
     * @return A list of all Store entities.
     * */
    public List<Store> getAllStores() {
        return storeRepository.findAll();
    }

    /***
     * Retrieves the price override for a specific product at a specific store.
     * @param productId The ID of the product.
     * @param storeId The ID of the store.
     * @return The StorePriceOverride entity if it exists, otherwise null.
     */

    public StorePriceOverride getStorePrice(Long productId, Long storeId) {
        return priceOverrideRepository.findByStoreId(storeId).stream()
                .filter(p -> p.getProduct().getId().equals(productId))
                .findFirst().orElse(null);
    }

    public BigDecimal getLocalPriceOrGlobal(Long productId, Long storeId) {
        StorePriceOverride override = getStorePrice(productId, storeId);
        if (override != null) return override.getLocalPrice();

        return productRepository.findById(productId)
                .map(Product::getGlobalPrice)
                .orElseThrow(() -> new ResourceNotFoundException("Cannot determine price: Product ID " + productId + " does not exist."));
    }


    //#region Read-only replicated data
    @Transactional(readOnly = true)
    public List<CustomerProfile> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Sale> getSalesByStore(String code) {
        Store store = storeRepository.findByCode(code);
        if (store == null) {
            return java.util.Collections.emptyList();
        }
        return saleRepository.findByStoreId(store.getId());
    }

    @Transactional(readOnly = true)
    public List<SaleItem> getSaleItemsBySale(Long saleId) {
        return saleItemRepository.findBySaleId(saleId);
    }

    @Transactional(readOnly = true)
    public List<Payment> getPaymentsBySale(Long saleId) {
        return paymentRepository.findBySaleId(saleId);
    }

    /*@Transactional(readOnly = true)
    public BigDecimal getStock(Long storeId, Long productId) {
        return i.getStockAtStore(storeId, productId);
    }*/

}
