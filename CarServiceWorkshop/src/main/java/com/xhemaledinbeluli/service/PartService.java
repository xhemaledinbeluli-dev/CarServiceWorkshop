package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.Part;
import com.xhemaledinbeluli.repository.PartRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

/** The stock: list, add and change parts (FR-10, FR-11). Only for the manager. */
public class PartService {

    private final PartRepository repository;

    public PartService(PartRepository repository) {
        this.repository = repository;
    }

    public List<Part> findAll(boolean lowStockOnly) throws SQLException {
        return repository.findAll(lowStockOnly);
    }

    /** Saves a new part (id 0) or the changes to an existing one. Received is added to the stock of an existing part. */
    public void save(Part part, int received) throws SQLException {
        CurrentUser.checkIsManager();
        String number = Validation.required(part.partNumber(), "Part number", 30).toUpperCase(Locale.ROOT);
        String name = Validation.required(part.name(), "Name", 100);
        if (part.unitPrice() == null) {
            throw new IllegalArgumentException("Enter the price.");
        }
        if (part.reorderLevel() < 0) {
            throw new IllegalArgumentException("Enter the reorder level.");
        }
        if (part.stockQuantity() < 0 || received < 0) {
            throw new IllegalArgumentException("Enter the quantity in stock.");
        }
        Part sameNumber = repository.findByNumber(number);
        if (sameNumber != null && sameNumber.partId() != part.partId()) {
            throw new IllegalArgumentException("A part with the number " + number + " already exists.");
        }

        Part clean = new Part(part.partId(), number, name, part.unitPrice(),
                part.stockQuantity(), part.reorderLevel(), 0);
        if (part.partId() == 0) {
            repository.create(clean);
        } else {
            repository.update(clean, received);
        }
    }
}
