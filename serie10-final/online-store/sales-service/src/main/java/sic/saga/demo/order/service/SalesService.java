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
package sic.saga.demo.order.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sic.saga.demo.order.dto.SaleResponseDTO;
import sic.saga.demo.order.entity.Sale;
import sic.saga.demo.order.repository.SaleRepository;

import java.util.List;
import java.util.Optional;

/**
 * Business logic service for managing sales
 * Provides read operations for sales data
 */
@Service
public class SalesService {


    @Autowired
    private SaleRepository saleRepository;

    /**
     * Get sale by ID
     */
    @Transactional(readOnly = true)
    public Optional<Sale> getSaleById(Long saleId) {
        return saleRepository.findById(saleId);
    }

    /**
     * Get all sales by customer email
     */
    @Transactional(readOnly = true)
    public List<Sale> getSalesByCustomer(String email) {
        return saleRepository.findByCustomerEmail(email);
    }

    /**
     * Create a new sale (called after successful SAGA completion)
     */
    @Transactional
    public Sale createSale(Sale sale) {
        return saleRepository.saveAndFlush(sale);
    }

    /**
     * Convert sale to response DTO
     */
    public SaleResponseDTO toResponseDTO(Sale sale) {
        return new SaleResponseDTO(sale);
    }
}

