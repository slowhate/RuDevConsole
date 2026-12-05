package com.slowhate.rustoredevconsole.data.model

data class AuthRequest(
    val keyId: String,
    val timestamp: String,
    val signature: String
)

// Обёртка, в которую API заворачивает все ответы
data class AuthResponse(
    val code: String?,
    val message: String?,
    val body: AuthBody?
)

data class AuthBody(
    val jwe: String?,
    val ttl: Int?
)

// Список приложений тоже приходит внутри обёртки: body.content
data class ApplicationsResponse(
    val code: String?,
    val message: String?,
    val body: ApplicationsBody?
)

data class ApplicationsBody(
    val content: List<Application>?
)

data class Application(
    val appId: Long?,
    val appName: String?,
    val packageName: String?,
    val appStatus: String?,
    val companyName: String?
)

data class VersionsResponse(
    val code: String?,
    val message: String?,
    val body: VersionsBody?
)

data class VersionsBody(
    val content: List<Version>?,
    val totalElements: Int?
)

data class Version(
    val versionId: Long?,
    val versionName: String?,
    val versionCode: Long,
    val versionStatus: String?
)

data class ReviewsResponse(
    val code: String?,
    val message: String?,
    val body: List<Review>?   // внимание: сразу массив, без обёртки content
)

data class Review(
    val commentId: Long?,
    val userName: String?,
    val appRating: Int?,
    val commentStatus: String?,
    val commentDate: String?,
    val commentText: String?,
    val likeCounter: Int?,
    val dislikeCounter: Int?,
    val appVersionName: String?,
    val edited: Boolean?,
    val devResponses: List<DevResponse>?
)

data class DevResponse(
    val text: String?,
    val createdAt: String?
)

data class AnswerRequest(val message: String)

data class AnswerResponse(
    val code: String?,
    val message: String?,
    val body: AnswerBody?
)

data class AnswerBody(val id: Long?)

data class CommitResponse(
    val code: String?,
    val message: String?
)

data class SimpleResponse(
    val code: String?,
    val message: String?
)

data class PublishSettingsRequest(
    val publishType: String?   // INSTANTLY | MANUAL | DELAYED
)

data class DraftRequest(
    val versionName: String,
    val versionCode: Long
)

data class DraftResponse(
    val code: String?,
    val message: String?,
    val body: DraftBody?
)

data class DraftBody(val versionId: Long?)

data class UploadResponse(
    val code: String?,
    val message: String?
)

data class VersionDetailResponse(
    val code: String?,
    val message: String?,
    val body: VersionDetail?
)

data class VersionDetail(
    val versionId: Long?,
    val versionName: String?,
    val versionCode: Long?,
    val versionStatus: String?,
    val statusComment: String?,      // причина отклонения — главное для rejected-версий
    val publishType: String?,
    val whatsNew: String?,
    val shortDescription: String?,
    val fullDescription: String?,
    val ageLegal: String?,
    val categories: List<String>?
)

data class RatingResponse(
    val code: String?,
    val message: String?,
    val body: RatingBody?
)

data class RatingBody(
    val averageUserRating: Double?,
    val totalRatings: Int?,
    val totalResponses: Int?,
    val ratingsNoComments: Int?,
    val ratings: RatingCounts?
)

data class RatingCounts(
    val amountFive: Int?,
    val amountFour: Int?,
    val amountThree: Int?,
    val amountTwo: Int?,
    val amountOne: Int?
)

