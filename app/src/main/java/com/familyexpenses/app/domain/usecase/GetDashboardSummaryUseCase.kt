package com.familyexpenses.app.domain.usecase

import com.familyexpenses.app.data.repository.DashboardRepository
import com.familyexpenses.app.domain.model.DashboardSummary
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class GetDashboardSummaryUseCase @Inject constructor(
    private val dashboardRepository: DashboardRepository,
) {
    operator fun invoke(
        currentMonthFlow: Flow<YearMonth> = flowOf(YearMonth.now(ZoneId.systemDefault())),
    ): Flow<DashboardSummary> = dashboardRepository.observeSummary(currentMonthFlow)
}
