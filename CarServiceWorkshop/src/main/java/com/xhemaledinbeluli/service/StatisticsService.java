package com.xhemaledinbeluli.service;

import com.xhemaledinbeluli.model.MonthRevenue;
import com.xhemaledinbeluli.model.ServiceCount;
import com.xhemaledinbeluli.model.Statistics;
import com.xhemaledinbeluli.repository.StatisticsRepository;

import java.sql.SQLException;
import java.util.List;

/** The statistics. Only for the manager. */
public class StatisticsService {

    private final StatisticsRepository repository;

    public StatisticsService(StatisticsRepository repository) {
        this.repository = repository;
    }

    public Statistics findKeyNumbers() throws SQLException {
        CurrentUser.checkIsManager();
        return repository.findKeyNumbers();
    }

    public List<MonthRevenue> findRevenuePerMonth() throws SQLException {
        CurrentUser.checkIsManager();
        return repository.findRevenuePerMonth();
    }

    public List<ServiceCount> findTopServices() throws SQLException {
        CurrentUser.checkIsManager();
        return repository.findTopServices();
    }
}
