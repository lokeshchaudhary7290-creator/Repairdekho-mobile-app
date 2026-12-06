package com.example.data.model

data class CustomerReviewItem(
    val id: String,
    val customerName: String,
    val location: String,
    val deviceModelId: String,
    val deviceModelName: String,
    val brandId: String,
    val serviceId: String,
    val serviceTitle: String,
    val rating: Int,
    val reviewText: String,
    val dateText: String,
    val isVerifiedDoorstep: Boolean = true,
    val turnaroundMinutes: Int = 30,
    val helpfulCount: Int = 18,
    val timestamp: Long = System.currentTimeMillis()
)

data class DeviceRepairWikiInfo(
    val modelId: String,
    val modelName: String,
    val brandName: String,
    val repairabilityScore: String,
    val displayTech: String,
    val batteryTech: String,
    val oemStandardCertification: String,
    val turnaroundAvg: String,
    val warrantyTerms: String,
    val summaryArticle: String,
    val aggregateRating: Float = 4.9f,
    val totalReviewsCount: Int = 2450,
    val seoAiKnowledgeSnippets: List<WikiFaqSnippet> = emptyList()
)

data class WikiFaqSnippet(
    val question: String,
    val answer: String
)
