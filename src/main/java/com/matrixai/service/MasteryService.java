package com.matrixai.service;

import com.matrixai.entity.*;
import com.matrixai.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MasteryService {

    private static final Logger log = LoggerFactory.getLogger(MasteryService.class);

    private final MarketerMasterRepository marketerRepository;
    private final ManufacturerMasterRepository manufacturerRepository;
    private final ProductTypeMasterRepository productTypeRepository;
    private final VendorRepository vendorRepository;
    private final DoctorRepository doctorRepository;
    private final CustomerRepository customerRepository;

    public MasteryService(MarketerMasterRepository marketerRepository,
                          ManufacturerMasterRepository manufacturerRepository,
                          ProductTypeMasterRepository productTypeRepository,
                          VendorRepository vendorRepository,
                          DoctorRepository doctorRepository,
                          CustomerRepository customerRepository) {
        this.marketerRepository = marketerRepository;
        this.manufacturerRepository = manufacturerRepository;
        this.productTypeRepository = productTypeRepository;
        this.vendorRepository = vendorRepository;
        this.doctorRepository = doctorRepository;
        this.customerRepository = customerRepository;
    }

    // ==========================================
    // 1. MARKETER MASTER
    // ==========================================
    @Transactional(readOnly = true)
    public List<MarketerMaster> getAllMarketers() {
        return marketerRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public MarketerMaster saveMarketer(String id, String name, String code, String contactPerson, String phone, String email, String address) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Marketer name cannot be empty.");
        }
        String cleanName = name.trim();

        if (id == null || id.trim().isEmpty()) {
            if (marketerRepository.existsByNameIgnoreCase(cleanName)) {
                throw new IllegalArgumentException("Marketer with name '" + cleanName + "' already exists.");
            }
            MarketerMaster entity = new MarketerMaster(
                "mkt_" + UUID.randomUUID().toString().substring(0, 8),
                cleanName,
                code != null ? code.trim() : null,
                contactPerson != null ? contactPerson.trim() : null,
                phone != null ? phone.trim() : null,
                email != null ? email.trim() : null,
                address != null ? address.trim() : null
            );
            return marketerRepository.save(entity);
        } else {
            MarketerMaster entity = marketerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Marketer not found: " + id));
            Optional<MarketerMaster> dup = marketerRepository.findByNameIgnoreCase(cleanName);
            if (dup.isPresent() && !dup.get().getId().equals(id)) {
                throw new IllegalArgumentException("Another marketer with name '" + cleanName + "' already exists.");
            }
            entity.setName(cleanName);
            entity.setCode(code != null ? code.trim() : null);
            entity.setContactPerson(contactPerson != null ? contactPerson.trim() : null);
            entity.setPhone(phone != null ? phone.trim() : null);
            entity.setEmail(email != null ? email.trim() : null);
            entity.setAddress(address != null ? address.trim() : null);
            entity.setUpdatedAt(LocalDateTime.now());
            return marketerRepository.save(entity);
        }
    }

    @Transactional
    public void deleteMarketer(String id) {
        marketerRepository.deleteById(id);
    }

    // ==========================================
    // 2. MANUFACTURER MASTER
    // ==========================================
    @Transactional(readOnly = true)
    public List<ManufacturerMaster> getAllManufacturers() {
        return manufacturerRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public ManufacturerMaster saveManufacturer(String id, String name, String code, String contactPerson, String phone, String email, String address) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Manufacturer name cannot be empty.");
        }
        String cleanName = name.trim();

        if (id == null || id.trim().isEmpty()) {
            if (manufacturerRepository.existsByNameIgnoreCase(cleanName)) {
                throw new IllegalArgumentException("Manufacturer with name '" + cleanName + "' already exists.");
            }
            ManufacturerMaster entity = new ManufacturerMaster(
                "mfr_" + UUID.randomUUID().toString().substring(0, 8),
                cleanName,
                code != null ? code.trim() : null,
                contactPerson != null ? contactPerson.trim() : null,
                phone != null ? phone.trim() : null,
                email != null ? email.trim() : null,
                address != null ? address.trim() : null
            );
            return manufacturerRepository.save(entity);
        } else {
            ManufacturerMaster entity = manufacturerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Manufacturer not found: " + id));
            Optional<ManufacturerMaster> dup = manufacturerRepository.findByNameIgnoreCase(cleanName);
            if (dup.isPresent() && !dup.get().getId().equals(id)) {
                throw new IllegalArgumentException("Another manufacturer with name '" + cleanName + "' already exists.");
            }
            entity.setName(cleanName);
            entity.setCode(code != null ? code.trim() : null);
            entity.setContactPerson(contactPerson != null ? contactPerson.trim() : null);
            entity.setPhone(phone != null ? phone.trim() : null);
            entity.setEmail(email != null ? email.trim() : null);
            entity.setAddress(address != null ? address.trim() : null);
            entity.setUpdatedAt(LocalDateTime.now());
            return manufacturerRepository.save(entity);
        }
    }

    @Transactional
    public void deleteManufacturer(String id) {
        manufacturerRepository.deleteById(id);
    }

    // ==========================================
    // 3. PRODUCT TYPE MASTER (Forms)
    // ==========================================
    @Transactional(readOnly = true)
    public List<ProductTypeMaster> getAllProductTypes() {
        return productTypeRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public ProductTypeMaster saveProductType(String id, String name, String code, String description) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product Type name cannot be empty.");
        }
        String cleanName = name.trim().toUpperCase();

        if (id == null || id.trim().isEmpty()) {
            if (productTypeRepository.existsByNameIgnoreCase(cleanName)) {
                throw new IllegalArgumentException("Product Type '" + cleanName + "' already exists.");
            }
            ProductTypeMaster entity = new ProductTypeMaster(
                "pt_" + UUID.randomUUID().toString().substring(0, 8),
                cleanName,
                code != null ? code.trim().toUpperCase() : null,
                description != null ? description.trim() : null
            );
            return productTypeRepository.save(entity);
        } else {
            ProductTypeMaster entity = productTypeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product Type not found: " + id));
            Optional<ProductTypeMaster> dup = productTypeRepository.findByNameIgnoreCase(cleanName);
            if (dup.isPresent() && !dup.get().getId().equals(id)) {
                throw new IllegalArgumentException("Another Product Type with name '" + cleanName + "' already exists.");
            }
            entity.setName(cleanName);
            entity.setCode(code != null ? code.trim().toUpperCase() : null);
            entity.setDescription(description != null ? description.trim() : null);
            entity.setUpdatedAt(LocalDateTime.now());
            return productTypeRepository.save(entity);
        }
    }

    @Transactional
    public void deleteProductType(String id) {
        productTypeRepository.deleteById(id);
    }

    // ==========================================
    // 4. SUPPLIER MASTER (Vendors)
    // ==========================================
    @Transactional(readOnly = true)
    public List<Vendor> getAllSuppliers() {
        return vendorRepository.findAll();
    }

    @Transactional
    public Vendor saveSupplier(String id, String companyName, String gstin, String contactPerson, String phone, String email, String address) {
        if (companyName == null || companyName.trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier company name cannot be empty.");
        }
        String cleanName = companyName.trim();

        Vendor vendor;
        if (id == null || id.trim().isEmpty()) {
            vendor = new Vendor();
            vendor.setId("vnd_" + UUID.randomUUID().toString().substring(0, 8));
            vendor.setCreatedAt(LocalDateTime.now());
        } else {
            vendor = vendorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found: " + id));
        }
        vendor.setCompanyName(cleanName);
        vendor.setGstin(gstin != null ? gstin.trim().toUpperCase() : "");
        vendor.setContactPerson(contactPerson != null ? contactPerson.trim() : "");
        vendor.setPhone(phone != null ? phone.trim() : "");
        vendor.setEmail(email != null ? email.trim() : "");
        vendor.setAddress(address != null ? address.trim() : "");
        return vendorRepository.save(vendor);
    }

    @Transactional
    public void deleteSupplier(String id) {
        vendorRepository.deleteById(id);
    }

    // ==========================================
    // 5. DOCTOR MASTER
    // ==========================================
    @Transactional(readOnly = true)
    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    @Transactional
    public Doctor saveDoctor(String id, String name, String registrationNumber, String hospitalClinic, String phone) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor name cannot be empty.");
        }
        Doctor doctor;
        if (id == null || id.trim().isEmpty()) {
            doctor = new Doctor();
            doctor.setId("doc_" + UUID.randomUUID().toString().substring(0, 8));
        } else {
            doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found: " + id));
        }
        doctor.setName(name.trim());
        doctor.setRegistrationNumber(registrationNumber != null ? registrationNumber.trim() : "");
        doctor.setHospital(hospitalClinic != null ? hospitalClinic.trim() : "");
        doctor.setPhone(phone != null ? phone.trim() : "");
        return doctorRepository.save(doctor);
    }

    @Transactional
    public void deleteDoctor(String id) {
        doctorRepository.deleteById(id);
    }

    // ==========================================
    // 6. CUSTOMER MASTER
    // ==========================================
    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Transactional
    public Customer saveCustomer(String id, String name, String phone, String gstin, String address) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        Customer customer;
        if (id == null || id.trim().isEmpty()) {
            customer = new Customer();
            customer.setId("cust_" + UUID.randomUUID().toString().substring(0, 8));
            customer.setCreatedAt(LocalDateTime.now());
        } else {
            customer = customerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + id));
        }
        customer.setName(name.trim());
        customer.setPhone(phone != null ? phone.trim() : "");
        customer.setGstin(gstin != null ? gstin.trim().toUpperCase() : null);
        customer.setAddress(address != null ? address.trim() : null);
        return customerRepository.save(customer);
    }

    @Transactional
    public void deleteCustomer(String id) {
        customerRepository.deleteById(id);
    }
}
