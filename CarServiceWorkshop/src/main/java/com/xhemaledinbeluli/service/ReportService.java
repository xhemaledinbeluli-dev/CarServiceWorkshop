package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.MechanicReportRow;
import com.xhemaledinbeluli.model.PartReportRow;
import com.xhemaledinbeluli.repository.ReportRepository;

import java.sql.SQLException;
import java.util.List;

/** The reports (FR-12). Only for the manager. */
public class ReportService {

    private final ReportRepository repository;

    public ReportService(ReportRepository repository) {
        this.repository = repository;
    }

    public List<MechanicReportRow> findMechanicWork() throws SQLException {
        CurrentUser.checkIsManager();
        return repository.findMechanicWork();
    }

    public List<PartReportRow> findPartRevenue() throws SQLException {
        CurrentUser.checkIsManager();
        return repository.findPartRevenue();
    }
}
