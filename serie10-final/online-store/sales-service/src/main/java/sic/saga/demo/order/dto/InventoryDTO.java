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
package sic.saga.demo.order.dto;

import java.math.BigDecimal;

public class InventoryDTO {

    private String storeCode;
    private String storeAddress;
    private String productSku;
    private BigDecimal qtyOnHand;
    private BigDecimal safetyStock;

    public InventoryDTO(
            String storeCode,
            String storeAddress,
            String productSku,
            BigDecimal qtyOnHand,
            BigDecimal safetyStock) {

        this.storeCode = storeCode;
        this.storeAddress = storeAddress;
        this.productSku = productSku;
        this.qtyOnHand = qtyOnHand;
        this.safetyStock = safetyStock;
    }

    public String getStoreCode() {
        return storeCode;
    }

    public String getStoreAddress() { return storeAddress; }

    public String getProductSku() {
        return productSku;
    }

    public BigDecimal getQtyOnHand() {
        return qtyOnHand;
    }

    public BigDecimal getSafetyStock() {
        return safetyStock;
    }
}

