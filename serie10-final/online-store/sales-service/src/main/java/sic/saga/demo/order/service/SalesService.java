package sic.saga.demo.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sic.saga.demo.order.dto.CreateSaleRequestDTO;
import sic.saga.demo.order.dto.SaleItemRequestDTO;
import sic.saga.demo.order.dto.SaleResponseDTO;
import sic.saga.demo.order.entity.Sale;
import sic.saga.demo.order.entity.SaleItem;
import sic.saga.demo.order.entity.SaleStatus;
import sic.saga.demo.order.repository.SaleRepository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Business logic service for managing sales
 */
@Service
public class SalesService {

    private static final Logger logger = LoggerFactory.getLogger(SalesService.class);

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private StockIntegrationService stockIntegrationService;

    /**
     * Create a new sale (before SAGA execution)
     */
    @Transactional
    public Sale createSale(CreateSaleRequestDTO request, String sagaId) {
        logger.info("Creating sale with saga ID: {}", sagaId);

        // Calculate total
        BigDecimal totalAmount = request.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Create sale entity
        Sale sale = new Sale(sagaId, request.getCustomerName(), request.getCustomerEmail(), totalAmount);
        sale.setStatus(SaleStatus.PENDING);

        // Create sale items
        for (SaleItemRequestDTO itemDto : request.getItems()) {
            SaleItem item = new SaleItem(
                    itemDto.getSku(),
                    null, // Product name can be fetched from stock service if needed
                    itemDto.getQuantity(),
                    itemDto.getUnitPrice()
            );
            sale.addItem(item);
        }

        Sale savedSale = saleRepository.save(sale);
        logger.info("Sale created with ID: {}", savedSale.getId());

        return savedSale;
    }

    /**
     * Update sale status
     */
    @Transactional
    public Sale updateSaleStatus(String sagaId, SaleStatus status) {
        Optional<Sale> saleOpt = saleRepository.findBySagaId(sagaId);
        if (saleOpt.isPresent()) {
            Sale sale = saleOpt.get();
            sale.setStatus(status);

            if (status == SaleStatus.COMPLETED) {
                sale.markCompleted();
            } else if (status == SaleStatus.CANCELLED) {
                sale.markCancelled();
            } else if (status == SaleStatus.REFUNDED) {
                sale.markRefunded();
            }

            return saleRepository.save(sale);
        }
        return null;
    }

    /**
     * Update sale with payment transaction ID
     */
    @Transactional
    public Sale updatePaymentInfo(String sagaId, String transactionId) {
        Optional<Sale> saleOpt = saleRepository.findBySagaId(sagaId);
        if (saleOpt.isPresent()) {
            Sale sale = saleOpt.get();
            sale.setPaymentTransactionId(transactionId);
            return saleRepository.save(sale);
        }
        return null;
    }

    /**
     * Update sale with allocated store
     */
    @Transactional
    public Sale updateAllocatedStore(String sagaId, String storeCode) {
        Optional<Sale> saleOpt = saleRepository.findBySagaId(sagaId);
        if (saleOpt.isPresent()) {
            Sale sale = saleOpt.get();
            sale.setAllocatedStoreCode(storeCode);
            return saleRepository.save(sale);
        }
        return null;
    }

    /**
     * Get sale by saga ID
     */
    @Transactional(readOnly = true)
    public Optional<Sale> getSaleBySagaId(String sagaId) {
        return saleRepository.findBySagaId(sagaId);
    }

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
     * Validate stock availability for a sale request
     */
    public boolean validateStockAvailability(CreateSaleRequestDTO request) {
        Map<String, Integer> itemsMap = new HashMap<>();
        for (SaleItemRequestDTO item : request.getItems()) {
            itemsMap.put(item.getSku(), item.getQuantity());
        }

        // Check if any store can fulfill the entire order
        String bestStore = stockIntegrationService.findBestStoreForOrder(itemsMap);

        if (bestStore != null) {
            logger.info("Store {} can fulfill the order", bestStore);
            return true;
        }

        // Check if total stock across all stores is sufficient
        List<String> unavailableItems = new ArrayList<>();
        for (SaleItemRequestDTO item : request.getItems()) {
            int totalAvailable = stockIntegrationService.getTotalAvailableStock(item.getSku());
            if (totalAvailable < item.getQuantity()) {
                logger.warn("Insufficient total stock for SKU {}: required={}, available={}",
                        item.getSku(), item.getQuantity(), totalAvailable);
                unavailableItems.add(String.format("%s (required: %d, available: %d)",
                        item.getSku(), item.getQuantity(), totalAvailable));
            }
        }

        if (!unavailableItems.isEmpty()) {
            throw new InsufficientStockException(
                    "Cannot fulfill order - insufficient stock for items",
                    unavailableItems
            );
        }

        logger.warn("No single store can fulfill the order, but total stock is available");
        throw new InsufficientStockException(
                "No single store can fulfill the entire order",
                request.getItems().stream().map(SaleItemRequestDTO::getSku).collect(Collectors.toList())
        );
    }

    /**
     * Allocate best store for a sale
     */
    public String allocateBestStore(CreateSaleRequestDTO request) {
        Map<String, Integer> itemsMap = new HashMap<>();
        for (SaleItemRequestDTO item : request.getItems()) {
            itemsMap.put(item.getSku(), item.getQuantity());
        }

        String bestStore = stockIntegrationService.findBestStoreForOrder(itemsMap);

        if (bestStore == null) {
            // Fallback to first available store with most items
            logger.warn("No optimal store found, using fallback allocation");
            bestStore = "ST-001"; // Default store
        }

        logger.info("Allocated store {} for sale", bestStore);
        return bestStore;
    }

    /**
     * Convert sale to response DTO
     */
    public SaleResponseDTO toResponseDTO(Sale sale) {
        return new SaleResponseDTO(sale);
    }
}

