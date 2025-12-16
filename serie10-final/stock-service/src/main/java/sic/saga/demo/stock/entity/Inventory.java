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
package sic.saga.demo.stock.entity;

import javax.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "inventory", schema = "retail")
public class Inventory {

    @EmbeddedId
    private InventoryId id;

    @MapsId("storeId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @MapsId("productId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "qty_on_hand", nullable = false, precision = 12, scale = 3)
    private BigDecimal qtyOnHand;

    @Column(name = "safety_stock", nullable = false, precision = 12, scale = 3)
    private BigDecimal safetyStock;

    protected Inventory() {} // JPA

    public Inventory(Store store, Product product, BigDecimal qtyOnHand, BigDecimal safetyStock) {
        this.store = store != null ? new Store(store) : null; // Defensive copy
        this.product = product != null ? new Product(product) : null; // Defensive copy
        this.qtyOnHand = qtyOnHand != null ? qtyOnHand : BigDecimal.ZERO;
        this.safetyStock = safetyStock != null ? safetyStock : BigDecimal.ZERO;
        this.id = new InventoryId(this.store.getId(), this.product.getId());
    }

    public Inventory(InventoryId id, BigDecimal qtyOnHand) {
        this.id = id;
        this.qtyOnHand = qtyOnHand;
    }

    public Store getStore() { return store; }
    public Product getProduct() { return product; }
    public BigDecimal getQtyOnHand() { return qtyOnHand; }
    public BigDecimal getSafetyStock() { return safetyStock; }

    public void setStore(Store store) {
        this.store = store != null ? new Store(store) : null; // Defensive copy
    }

    public void setProduct(Product product) {
        this.product = product != null ? new Product(product) : null; // Defensive copy
    }

    public void setQtyOnHand(BigDecimal qtyOnHand) {
        this.qtyOnHand = qtyOnHand;
    }

    public void setSafetyStock(BigDecimal safetyStock) {
        this.safetyStock = safetyStock;
    }
}
