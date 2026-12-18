package com.carrental.service;

import com.carrental.dao.DashboardDao;
import com.carrental.dto.response.DashboardStatsResponse;

public class DashboardService {

    private final DashboardDao dashboardDao;

    public DashboardService(DashboardDao dashboardDao) {
        this.dashboardDao = dashboardDao;
    }

    public DashboardStatsResponse getStats() {
        return dashboardDao.fetchStats();
    }
}
