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

import sic.saga.demo.order.dto.CreateSaleRequestDTO;
import sic.saga.demo.order.dto.SaleResponseDTO;
import sic.saga.demo.order.entity.Sale;
import sic.saga.demo.order.model.SagaLog;
import sic.saga.demo.order.service.OrderService;
import sic.saga.demo.order.service.SalesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;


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
        __logger.info("Creating sale for customer: {}", request.getCustomerName());

        OrderService.State sagaResult = _service.doSaga(orderMsg);

        if (sagaResult == OrderService.State.COMPLETE) {
            // Get the created sale from the last saga
            Optional<Sale> saleOpt = salesService.getSalesByCustomer(request.getCustomerEmail())
                    .stream()
                    .findFirst();

            if (saleOpt.isPresent()) {
                SaleResponseDTO response = salesService.toResponseDTO(saleOpt.get());
                return ResponseEntity.status(HttpStatus.CREATED).body(response);
            }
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



    @GetMapping("/order-service/{sagaId}")
    public ResponseEntity<String> createRequest(@PathVariable String sagaId) throws Exception {
        // process the object
        SagaLog s = _service.getSaga(sagaId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        //Result res = new Result("Success", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        return new ResponseEntity<>(new ObjectMapper().writeValueAsString(s), headers, HttpStatus.OK);
    }

}

