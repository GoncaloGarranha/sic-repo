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
package sic.saga.demo.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import sic.saga.demo.order.entity.StorePriceOverride;
import sic.saga.demo.order.entity.StorePriceOverrideID;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for StorePriceOverride entity
 * Provides access to hq.store_price_override table
 */
@Repository
public interface StorePriceOverrideRepository extends JpaRepository<StorePriceOverride, StorePriceOverrideID> {

    /**
     * Find price override for a specific store and product
     * @param storeId Store UUID
     * @param productId Product UUID
     * @return Optional containing the price override if found
     */
    @Query("SELECT spo FROM StorePriceOverride spo WHERE spo.id.storeId = :storeId AND spo.id.productId = :productId")
    Optional<StorePriceOverride> findByStoreIdAndProductId(@Param("storeId") Long storeId, @Param("productId") Long productId);
}

