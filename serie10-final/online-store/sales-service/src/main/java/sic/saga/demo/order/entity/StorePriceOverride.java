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
package sic.saga.demo.order.entity;

import javax.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * StorePriceOverride entity - maps to hq.store_price_override table
 * Represents store-specific price overrides for products
 */
@Entity
@Table(name = "store_price_override", schema = "hq")
@IdClass(StorePriceOverride.StorePriceOverrideId.class)
public class StorePriceOverride {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Id
    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "local_price", nullable = false)
    private BigDecimal localPrice;

    @Column(name = "updated_at")
    private ZonedDateTime updatedAt;

    // Constructors
    public StorePriceOverride() {
    }

    public StorePriceOverride(UUID productId, UUID storeId, BigDecimal localPrice) {
        this.productId = productId;
        this.storeId = storeId;
        this.localPrice = localPrice;
    }

    // Getters and Setters
    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public UUID getStoreId() {
        return storeId;
    }

    public void setStoreId(UUID storeId) {
        this.storeId = storeId;
    }

    public BigDecimal getLocalPrice() {
        return localPrice;
    }

    public void setLocalPrice(BigDecimal localPrice) {
        this.localPrice = localPrice;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(ZonedDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Composite primary key class for StorePriceOverride
     */
    public static class StorePriceOverrideId implements Serializable {
        private UUID productId;
        private UUID storeId;

        public StorePriceOverrideId() {
        }

        public StorePriceOverrideId(UUID productId, UUID storeId) {
            this.productId = productId;
            this.storeId = storeId;
        }

        public UUID getProductId() {
            return productId;
        }

        public void setProductId(UUID productId) {
            this.productId = productId;
        }

        public UUID getStoreId() {
            return storeId;
        }

        public void setStoreId(UUID storeId) {
            this.storeId = storeId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            StorePriceOverrideId that = (StorePriceOverrideId) o;
            return Objects.equals(productId, that.productId) && Objects.equals(storeId, that.storeId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(productId, storeId);
        }
    }
}

