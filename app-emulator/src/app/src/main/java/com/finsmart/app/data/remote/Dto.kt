package com.finsmart.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
)

@Serializable
data class UserRead(
    val id: Long = 0L,
    val email: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class MessageResponse(
    val message: String? = null,
    val detail: String? = null,
)

@Serializable
data class AccountCreate(
    val name: String,
    val type: String = "checking",
    val balance: String = "0.00",
)

@Serializable
data class AccountRead(
    val id: Long,
    val name: String = "",
    val type: String = "checking",
    val balance: String = "0.00",
    @SerialName("created_at") val createdAt: String? = null,
)

object TxCategory {
    const val AUTO = "auto"
    const val GAS_STATION = "gas-station"
    const val PHARMACY = "pharmacy"
    const val BUSINESS_SERVICES = "business-services"
    const val CHARITY = "charity"
    const val HOUSEHOLD_SERVICES = "household-services"
    const val GOVERNMENT_PAYMENTS = "government-payments"
    const val FOOD_DELIVERY = "food-delivery"
    const val UTILITIES = "utilities"
    const val ART = "art"
    const val RESTAURANTS_CAFES = "restaurants-cafes"
    const val CINEMA_THEATRE = "cinema-theatre"
    const val COMMISSION = "commission"
    const val LOANS = "loans"
    const val GAMBLING = "gambling"
    const val MARKETPLACES = "marketplaces"
    const val MEDICAL_SERVICES = "medical-services"
    const val INVESTMENT = "investment"
    const val EDUCATION = "education"
    const val CLOTHING_SHOES = "clothing-shoes"
    const val WHOLESALE = "wholesale"
    const val PERFUME_COSMETICS = "perfume-cosmetics"
    const val PERSON_TRANSFERS = "person-transfers"
    const val TRANSPORT_DELIVERY = "transport-delivery"
    const val PETS = "pets"
    const val SUBSCRIPTIONS = "subscriptions"
    const val HOUSING = "housing"
    const val OTHERS = "others"
    const val TRAVEL = "travel"
    const val BEAUTY_SALONS = "beauty-salons"
    const val SELF_EMPLOYMENT = "self-employment"
    const val CASH_WITHDRAWAL = "cash-withdrawal"
    const val SPORTS_FITNESS = "sports-fitness"
    const val SUPERMARKETS = "supermarkets"
    const val TOBACCO_STORES = "tobacco-stores"
    const val TAXI_CAR_SHARING = "taxi-car-sharing"
    const val KIDS_PRODUCTS = "kids-products"
    const val HOME_PRODUCTS = "home-products"
    const val VEHICLE = "vehicle"
    const val INSURANCE = "insurance"
    const val HOBBIES = "hobbies"
    const val MEMBERSHIP = "membership"
    const val ELECTRONICS = "electronics"
    const val JEWELRY = "jewelry"
    const val TRANSFERS = "transfers"

    const val OTHER = "others"
    val ALL = listOf(AUTO, GAS_STATION, PHARMACY, BUSINESS_SERVICES, CHARITY, HOUSEHOLD_SERVICES, GOVERNMENT_PAYMENTS, FOOD_DELIVERY, UTILITIES, ART, RESTAURANTS_CAFES, CINEMA_THEATRE, COMMISSION, LOANS, GAMBLING, MARKETPLACES, MEDICAL_SERVICES, INVESTMENT, EDUCATION, CLOTHING_SHOES, WHOLESALE, PERFUME_COSMETICS, PERSON_TRANSFERS, TRANSPORT_DELIVERY, PETS, SUBSCRIPTIONS, HOUSING, OTHERS, TRAVEL, BEAUTY_SALONS, SELF_EMPLOYMENT, CASH_WITHDRAWAL, SPORTS_FITNESS, SUPERMARKETS, TOBACCO_STORES, TAXI_CAR_SHARING, KIDS_PRODUCTS, HOME_PRODUCTS, VEHICLE, INSURANCE, HOBBIES, MEMBERSHIP, ELECTRONICS, JEWELRY, TRANSFERS)

    fun label(code: String): String = LABELS[code] ?: code
    private val LABELS = mapOf(
        "auto" to "Авто", "gas-station" to "АЗС", "pharmacy" to "Аптека",
        "business-services" to "Бизнес-услуги", "charity" to "Благотворительность",
        "household-services" to "Бытовые услуги", "government-payments" to "Госуслуги и налоги",
        "food-delivery" to "Доставка еды", "utilities" to "ЖКХ", "art" to "Искусство",
        "restaurants-cafes" to "Кафе и рестораны", "cinema-theatre" to "Кино и театр",
        "commission" to "Комиссии", "loans" to "Кредиты и займы", "gambling" to "Азартные игры",
        "marketplaces" to "Маркетплейсы", "medical-services" to "Медуслуги",
        "investment" to "Инвестиции", "education" to "Образование",
        "clothing-shoes" to "Одежда и обувь", "wholesale" to "Оптовые закупки",
        "perfume-cosmetics" to "Парфюмерия и косметика",
        "person-transfers" to "Переводы другим", "transfers" to "Переводы себе",
        "transport-delivery" to "Транспорт и доставка", "pets" to "Питомцы",
        "subscriptions" to "Подписки", "housing" to "Жильё", "others" to "Прочее",
        "other" to "Прочее", "travel" to "Путешествия", "beauty-salons" to "Салоны красоты",
        "self-employment" to "Самозанятость", "cash-withdrawal" to "Снятие наличных",
        "sports-fitness" to "Спорт и фитнес", "supermarkets" to "Супермаркеты",
        "tobacco-stores" to "Табачные изделия", "taxi-car-sharing" to "Такси и каршеринг",
        "kids-products" to "Товары для детей", "home-products" to "Товары для дома",
        "vehicle" to "Автомобиль", "insurance" to "Страхование", "hobbies" to "Хобби",
        "membership" to "Членство и клубы", "electronics" to "Электроника",
        "jewelry" to "Ювелирные изделия", "salary" to "Зарплата",
    )
}

@Serializable
data class TransactionCreate(
    @SerialName("account_id") val accountId: Long,
    val amount: String,
    val type: String,
    val category: String,
    val ts: String,
    @SerialName("goal_id") val goalId: Long? = null,
)

@Serializable
data class TransactionRead(
    val id: Long,
    @SerialName("account_id") val accountId: Long? = null,
    val amount: String = "0",
    val balance: String = "0",
    val type: String = "expense",
    val category: String = TxCategory.OTHER,
    val ts: String = "",
    @SerialName("goal_id") val goalId: Long? = null,
)

@Serializable
data class GoalCreate(
    val name: String,
    @SerialName("target_amount") val targetAmount: String,
    val deadline: String? = null,
    @SerialName("account_id") val accountId: Long? = null,
)

@Serializable
data class GoalRead(
    val id: Long,
    val name: String = "",
    @SerialName("target_amount") val targetAmount: String = "0",
    @SerialName("current_amount") val currentAmount: String = "0",
    val deadline: String? = null,
    @SerialName("account_id") val accountId: Long? = null,
)

@Serializable
data class IncomeExpenseOut(
    @SerialName("total_income") val totalIncome: String = "0",
    @SerialName("total_expense") val totalExpense: String = "0",
    @SerialName("average_income") val averageIncome: String = "0",
    @SerialName("average_expense") val averageExpense: String = "0",
    @SerialName("income_transactions_count") val incomeTransactionsCount: Int = 0,
    @SerialName("expense_transactions_count") val expenseTransactionsCount: Int = 0,
    @SerialName("net_cash_flow") val netCashFlow: String = "0",
    @SerialName("savings_rate") val savingsRate: String? = null,
)

@Serializable
data class IncomeExpenseCategoryOut(
    val category: String = TxCategory.OTHER,
    @SerialName("total_income") val totalIncome: String = "0",
    @SerialName("total_expense") val totalExpense: String = "0",
    @SerialName("average_income") val averageIncome: String = "0",
    @SerialName("average_expense") val averageExpense: String = "0",
    @SerialName("net_cash_flow") val netCashFlow: String = "0",
    @SerialName("savings_rate") val savingsRate: String? = null,
)

@Serializable
data class IncomeExpenseTimeseriesOut(
    val bucket: String = "",
    @SerialName("total_income") val totalIncome: String = "0",
    @SerialName("total_expense") val totalExpense: String = "0",
    @SerialName("net_cash_flow") val netCashFlow: String = "0",
    @SerialName("savings_rate") val savingsRate: String? = null,
)

@Serializable
data class GoalStatOut(
    @SerialName("display_status") val displayStatus: String = "",
    @SerialName("months_left") val monthsLeft: Int? = null,
)

@Serializable
data class GoalDetailStatOut(
    val name: String = "",
    @SerialName("target_amount") val targetAmount: String = "0",
    @SerialName("current_amount") val currentAmount: String = "0",
    val deadline: String? = null,
    val remaining: String = "0",
    @SerialName("progress_pct") val progressPct: String? = null,
    @SerialName("months_left") val monthsLeft: Int? = null,
)

@Serializable
data class GoalPaymentStatOut(
    val name: String = "",
    @SerialName("target_amount") val targetAmount: String = "0",
    @SerialName("current_amount") val currentAmount: String = "0",
    @SerialName("recommended_monthly") val recommendedMonthly: String? = null,
    @SerialName("months_left") val monthsLeft: Int? = null,
)

@Serializable
data class ArticleListItem(
    val id: String,
    val title: String = "",
    val summary: String = "",
    val author: String = "",
    @SerialName("read_time_minutes") val readTimeMinutes: Int = 0,
)

@Serializable
data class ArticleListResponse(
    val articles: List<ArticleListItem> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class ArticleDetail(
    val id: String,
    val title: String = "",
    val summary: String = "",
    val author: String = "",
    @SerialName("read_time_minutes") val readTimeMinutes: Int = 0,
    @SerialName("content_html") val contentHtml: String = "",
)

@Serializable

data class UploadedTransaction(
    val id: Long = 0,
    val type: String = "expense",
    val amount: String = "0",
    val ts: String = "",
    val balance: String = "0",
    val category: String = "others",
    @SerialName("account_id") val accountId: Long? = null,
    @SerialName("goal_id") val goalId: Long? = null,
)

@Serializable
data class AccountUpdate(
    val name: String? = null,
    val type: String? = null,
    val balance: String? = null,
)

@Serializable
data class TransactionUpdate(
    val amount: String? = null,
    val type: String? = null,
    val category: String? = null,
    val ts: String? = null,
    @SerialName("goal_id") val goalId: Long? = null,
)

@Serializable
data class GoalUpdate(
    val name: String? = null,
    @SerialName("target_amount") val targetAmount: String? = null,
    @SerialName("current_amount") val currentAmount: String? = null,
    val deadline: String? = null,
    @SerialName("account_id") val accountId: Long? = null,
)

@Serializable
data class DailyReport(
    @SerialName("summury") val summary: String = "",
    val problems: String = "",
    val successes: String = "",
    val interpretation: String = "",
)

@Serializable
data class MonthlyReport(
    @SerialName("summury") val summary: String = "",
    @SerialName("verdict_status") val verdictStatus: String = "",
    val problems: String = "",
    val successes: String = "",
    val interpretation: String = "",
)
