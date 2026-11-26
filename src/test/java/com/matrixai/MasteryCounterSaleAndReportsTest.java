package com.matrixai;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import com.matrixai.security.AccessControlService;
import com.matrixai.security.UserSession;
import com.matrixai.service.MasteryService;
import com.matrixai.service.PosBillingService;
import com.matrixai.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("Mastery, Counter Sale Separation, Admin Reports & Sale Rate Removal Tests")
public class MasteryCounterSaleAndReportsTest {

    // Mastery Mocks
    private MarketerMasterRepository marketerRepo;
    private ManufacturerMasterRepository manufacturerRepo;
    private ProductTypeMasterRepository productTypeRepo;
    private VendorRepository vendorRepo;
    private DoctorRepository doctorRepo;
    private CustomerRepository customerRepo;
    private MasteryService masteryService;

    // Reports & POS Mocks
    private AccessControlService accessControlService;
    private UserSession userSession;
    private SaleRepository saleRepo;
    private SaleItemRepository saleItemRepo;
    private CounterSaleRepository counterSaleRepo;
    private CounterSaleItemRepository counterSaleItemRepo;
    private PurchaseRepository purchaseRepo;
    private PurchaseItemRepository purchaseItemRepo;
    private BatchRepository batchRepo;
    private ProductRepository productRepo;
    private StockAdjustmentRepository stockAdjustmentRepo;
    private SalesReturnRepository salesReturnRepo;
    private FinancialYearRepository financialYearRepo;
    private AuditLogRepository auditLogRepo;
    private ReportService reportService;

    // POS Billing Service
    private PosBillingService posBillingService;

    @BeforeEach
    void setUp() {
        // Mastery setup
        marketerRepo = mock(MarketerMasterRepository.class);
        manufacturerRepo = mock(ManufacturerMasterRepository.class);
        productTypeRepo = mock(ProductTypeMasterRepository.class);
        vendorRepo = mock(VendorRepository.class);
        doctorRepo = mock(DoctorRepository.class);
        customerRepo = mock(CustomerRepository.class);
        masteryService = new MasteryService(marketerRepo, manufacturerRepo, productTypeRepo, vendorRepo, doctorRepo, customerRepo);

        // Security setup
        userSession = new UserSession();
        accessControlService = new AccessControlService(userSession);

        // Reports setup
        saleRepo = mock(SaleRepository.class);
        saleItemRepo = mock(SaleItemRepository.class);
        counterSaleRepo = mock(CounterSaleRepository.class);
        counterSaleItemRepo = mock(CounterSaleItemRepository.class);
        purchaseRepo = mock(PurchaseRepository.class);
        purchaseItemRepo = mock(PurchaseItemRepository.class);
        batchRepo = mock(BatchRepository.class);
        productRepo = mock(ProductRepository.class);
        stockAdjustmentRepo = mock(StockAdjustmentRepository.class);
        salesReturnRepo = mock(SalesReturnRepository.class);
        financialYearRepo = mock(FinancialYearRepository.class);
        auditLogRepo = mock(AuditLogRepository.class);

        reportService = new ReportService(
            accessControlService, saleRepo, saleItemRepo, counterSaleRepo,
            counterSaleItemRepo, purchaseRepo, purchaseItemRepo, batchRepo,
            productRepo, customerRepo, stockAdjustmentRepo, salesReturnRepo
        );

        posBillingService = new PosBillingService();
        ReflectionTestUtils.setField(posBillingService, "saleRepository", saleRepo);
        ReflectionTestUtils.setField(posBillingService, "saleItemRepository", saleItemRepo);
        ReflectionTestUtils.setField(posBillingService, "batchRepository", batchRepo);
        ReflectionTestUtils.setField(posBillingService, "customerRepository", customerRepo);
        ReflectionTestUtils.setField(posBillingService, "doctorRepository", doctorRepo);
        ReflectionTestUtils.setField(posBillingService, "financialYearRepository", financialYearRepo);
        ReflectionTestUtils.setField(posBillingService, "stockAdjustmentRepository", stockAdjustmentRepo);
        ReflectionTestUtils.setField(posBillingService, "auditLogRepository", auditLogRepo);
        ReflectionTestUtils.setField(posBillingService, "counterSaleRepository", counterSaleRepo);
        ReflectionTestUtils.setField(posBillingService, "counterSaleItemRepository", counterSaleItemRepo);
    }

    // =========================================================================
    // 1. SALE RATE REMOVAL VERIFICATION
    // =========================================================================
    @Test
    @DisplayName("Verify sellingPrice/saleRate is completely absent from Batch entity")
    void testSaleRateRemovedFromBatch() {
        for (Field f : Batch.class.getDeclaredFields()) {
            assertNotEquals("sellingPrice", f.getName(), "sellingPrice field must NOT exist on Batch");
            assertNotEquals("saleRate", f.getName(), "saleRate field must NOT exist on Batch");
        }

        for (Method m : Batch.class.getDeclaredMethods()) {
            assertNotEquals("getSellingPrice", m.getName(), "getSellingPrice method must NOT exist on Batch");
            assertNotEquals("setSellingPrice", m.getName(), "setSellingPrice method must NOT exist on Batch");
            assertNotEquals("getSaleRate", m.getName(), "getSaleRate method must NOT exist on Batch");
            assertNotEquals("setSaleRate", m.getName(), "setSaleRate method must NOT exist on Batch");
        }
    }

    // =========================================================================
    // 2. MASTERY SECTION CRUD & VALIDATION
    // =========================================================================
    @Test
    @DisplayName("Mastery: Successfully create and validate Marketer Master")
    void testCreateMarketerMaster() {
        when(marketerRepo.existsByNameIgnoreCase("Cipla Marketers")).thenReturn(false);
        when(marketerRepo.save(any(MarketerMaster.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MarketerMaster saved = masteryService.saveMarketer(null, "Cipla Marketers", "CIP", "Ramesh", "9876543210", "cipla@pharma.com", "Mumbai");
        assertNotNull(saved);
        assertEquals("Cipla Marketers", saved.getName());
        assertEquals("CIP", saved.getCode());

        // Test duplicate rejection
        when(marketerRepo.existsByNameIgnoreCase("Cipla Marketers")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () ->
            masteryService.saveMarketer(null, "Cipla Marketers", "CIP", "Ramesh", "9876543210", "cipla@pharma.com", "Mumbai")
        );
    }

    @Test
    @DisplayName("Mastery: Successfully create and validate Manufacturer Master")
    void testCreateManufacturerMaster() {
        when(manufacturerRepo.existsByNameIgnoreCase("Sun Pharma Ltd")).thenReturn(false);
        when(manufacturerRepo.save(any(ManufacturerMaster.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ManufacturerMaster saved = masteryService.saveManufacturer(null, "Sun Pharma Ltd", "SUN", "Suresh", "9123456780", "contact@sun.com", "Vadodara");
        assertNotNull(saved);
        assertEquals("Sun Pharma Ltd", saved.getName());
        assertEquals("SUN", saved.getCode());

        // Test duplicate rejection
        when(manufacturerRepo.existsByNameIgnoreCase("Sun Pharma Ltd")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () ->
            masteryService.saveManufacturer(null, "Sun Pharma Ltd", "SUN", "Suresh", "9123456780", "contact@sun.com", "Vadodara")
        );
    }

    @Test
    @DisplayName("Mastery: Successfully create and validate Product Type Master")
    void testCreateProductTypeMaster() {
        when(productTypeRepo.existsByNameIgnoreCase("SYRUP")).thenReturn(false);
        when(productTypeRepo.save(any(ProductTypeMaster.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductTypeMaster saved = masteryService.saveProductType(null, "SYRUP", "SYR", "Liquid oral suspension");
        assertNotNull(saved);
        assertEquals("SYRUP", saved.getName());
        assertEquals("SYR", saved.getCode());

        // Test empty name rejection
        assertThrows(IllegalArgumentException.class, () -> masteryService.saveProductType(null, "", "SYR", ""));
    }

    // =========================================================================
    // 3. SEPARATION OF COUNTER SALES FROM REGULAR SALES
    // =========================================================================
    @Test
    @DisplayName("Counter Sale: Saves to counter_sales and NOT regular sale table, and decrements stock")
    void testCounterSaleSeparation() {
        FinancialYear fy = new FinancialYear();
        fy.setId("fy_2026_27");
        fy.setName("2026-2027");
        fy.setActive(true);
        fy.setClosed(false);
        when(financialYearRepo.findById("fy_2026_27")).thenReturn(Optional.of(fy));
        when(financialYearRepo.findByIsActiveTrue()).thenReturn(Optional.of(fy));

        Batch batch = new Batch();
        batch.setId("bat_001");
        batch.setBatchNumber("B123");
        batch.setCurrentStock(50);
        batch.setMrp(BigDecimal.valueOf(100.00));
        batch.setPurchasePrice(BigDecimal.valueOf(70.00));
        batch.setExpiryDate(LocalDateTime.now().plusMonths(12));
        Product prod = new Product();
        prod.setId("prod_001");
        prod.setName("Paracetamol 650mg");
        prod.setGstRate(BigDecimal.valueOf(12.0));
        batch.setProduct(prod);

        when(batchRepo.findById("bat_001")).thenReturn(Optional.of(batch));
        when(batchRepo.atomicStockDecrement("bat_001", 5)).thenReturn(1);
        when(counterSaleRepo.save(any(CounterSale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(counterSaleItemRepo.save(any(CounterSaleItem.class))).thenAnswer(inv -> inv.getArgument(0));

        PosBillingService.SaleRequestDto request = new PosBillingService.SaleRequestDto();
        request.financialYearId = "fy_2026_27";
        request.newCustomerName = "OTC Patient";
        request.newCustomerPhone = "9876543210";
        request.paymentMode = "CASH";
        request.totalAmount = BigDecimal.valueOf(500.00);
        request.totalTax = BigDecimal.valueOf(53.57);
        request.roundOff = BigDecimal.ZERO;
        request.items.add(new PosBillingService.CartItemDto(
            "bat_001", 5, BigDecimal.valueOf(100.00), BigDecimal.valueOf(70.00)
        ));

        PosBillingService.SaleResponseDto result = posBillingService.processCounterSale(
            request, "usr_staff", "Staff Member", "STAFF"
        );

        assertNotNull(result);
        assertTrue(result.success);

        // Verify CounterSaleRepository was saved
        verify(counterSaleRepo, times(1)).save(any(CounterSale.class));
        verify(counterSaleItemRepo, times(1)).save(any(CounterSaleItem.class));

        // CRITICAL: Ensure regular SaleRepository was NEVER called for Counter Sale!
        verify(saleRepo, never()).save(any(Sale.class));
    }

    // =========================================================================
    // 4. REPORTS SECTION: ADMIN ONLY RESTRICTION
    // =========================================================================
    @Test
    @DisplayName("Reports: Staff access to reports is rejected with SecurityException")
    void testReportsStaffAccessDenied() {
        User staff = new User();
        staff.setId("usr_staff");
        staff.setRole("STAFF");
        userSession.createSession(staff, new FinancialYear());

        LocalDateTime now = LocalDateTime.now();
        assertThrows(SecurityException.class, () -> reportService.getOverallSalesReport(now.minusDays(7), now));
        assertThrows(SecurityException.class, () -> reportService.getCounterSalesReport(now.minusDays(7), now));
        assertThrows(SecurityException.class, () -> reportService.getOverallPurchaseReport(now.minusDays(7), now));
        assertThrows(SecurityException.class, () -> reportService.getCustomerSalesReport(now.minusDays(7), now));
        assertThrows(SecurityException.class, () -> reportService.getAvailableStockReport());
    }

    @Test
    @DisplayName("Reports: Admin access is allowed")
    void testReportsAdminAccessAllowed() {
        User admin = new User();
        admin.setId("usr_admin");
        admin.setRole("ADMIN");
        userSession.createSession(admin, new FinancialYear());

        LocalDateTime now = LocalDateTime.now();
        when(saleRepo.findByCreatedAtBetweenOrderByCreatedAtDesc(any(), any())).thenReturn(Collections.emptyList());
        when(counterSaleRepo.findByCreatedAtBetweenOrderByCreatedAtDesc(any(), any())).thenReturn(Collections.emptyList());
        when(batchRepo.findAllWithProduct()).thenReturn(Collections.emptyList());

        assertDoesNotThrow(() -> reportService.getOverallSalesReport(now.minusDays(7), now));
        assertDoesNotThrow(() -> reportService.getCounterSalesReport(now.minusDays(7), now));
        assertDoesNotThrow(() -> reportService.getAvailableStockReport());
    }

    // =========================================================================
    // 5. INVENTORY FORMULA: COUNTER SALES INTEGRATION
    // Formula: Available Stock = Purchased Stock + Opening Stock - Regular Sales - Counter Sales - Adjustments
    // =========================================================================
    @Test
    @DisplayName("Inventory Calculation: Available Stock accounts for both Regular and Counter Sales")
    void testAvailableStockFormula() {
        User admin = new User();
        admin.setId("usr_admin");
        admin.setRole("ADMIN");
        userSession.createSession(admin, new FinancialYear());

        Product product = new Product();
        product.setId("p_1");
        product.setName("Amoxicillin 500mg");
        product.setForm("CAPSULE");

        Batch batch = new Batch();
        batch.setId("b_1");
        batch.setProduct(product);
        batch.setBatchNumber("AMX-001");
        batch.setCurrentStock(30); // Current physical stock = 30
        batch.setMrp(BigDecimal.valueOf(150.00));
        batch.setLocationRack("Rack-A2");

        when(batchRepo.findAllWithProduct()).thenReturn(List.of(batch));

        // Regular sales = 15 units
        SaleItem regularSaleItem = new SaleItem();
        regularSaleItem.setBatch(batch);
        regularSaleItem.setQuantity(15);
        when(saleItemRepo.findAll()).thenReturn(List.of(regularSaleItem));

        // Counter sales = 5 units
        CounterSaleItem csItem = new CounterSaleItem();
        csItem.setBatch(batch);
        csItem.setQuantity(5);
        when(counterSaleItemRepo.findAll()).thenReturn(List.of(csItem));

        List<ReportService.InventoryStockReportItem> reports = reportService.getAvailableStockReport();
        assertEquals(1, reports.size());
        ReportService.InventoryStockReportItem report = reports.get(0);

        assertEquals("Amoxicillin 500mg", report.getMedicineName());
        assertEquals(15, report.getRegularSalesQty());
        assertEquals(5, report.getCounterSalesQty());
        assertEquals(30, report.getAvailableStock(), "Available Stock must equal 30");
        // Total Purchased = Available Stock (30) + Regular Sales (15) + Counter Sales (5) = 50
        assertEquals(50, report.getTotalPurchased());
    }
}
