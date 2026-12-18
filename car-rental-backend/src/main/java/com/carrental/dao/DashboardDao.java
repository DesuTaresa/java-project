package com.carrental.dao;

import com.carrental.dto.response.DashboardStatsResponse;

public interface DashboardDao {

    DashboardStatsResponse fetchStats();
}
